use std::fs::{self, OpenOptions};
use std::io::Write;
use std::path::{Path, PathBuf};
use std::process::{Command, Stdio};

use anyhow::{Context, Result, bail};
use rmcp::{
    ServiceExt,
    handler::server::wrapper::Parameters,
    model::{CallToolResult, ContentBlock},
    schemars, tool, tool_router,
    transport::stdio,
};
use serde::Deserialize;
use serde_json::{Value, json};

const MAX_CONTENT_BYTES: usize = 1024 * 1024;

#[derive(Clone)]
struct DisplayLibMcp {
    data_dir: PathBuf,
    analyzer: PathBuf,
}

#[derive(Clone, Copy, Debug, Deserialize, schemars::JsonSchema)]
#[serde(rename_all = "lowercase")]
enum Kind {
    Screen,
    Particle,
    Script,
    Config,
    Policy,
}

impl Kind {
    fn folder(&self) -> &'static str {
        match self {
            Self::Screen => "screens",
            Self::Particle => "particles",
            Self::Script => "scripts",
            Self::Config | Self::Policy => ".",
        }
    }

    fn extension(&self) -> &'static str {
        match self {
            Self::Script => "jmp",
            Self::Policy => "jma",
            _ => "jmc",
        }
    }

    fn as_str(&self) -> &'static str {
        match self {
            Self::Screen => "screen",
            Self::Particle => "particle",
            Self::Script => "script",
            Self::Config => "config",
            Self::Policy => "policy",
        }
    }

    fn fixed_id(&self) -> Option<&'static str> {
        match self {
            Self::Config => Some("config"),
            Self::Policy => Some("scripts"),
            _ => None,
        }
    }
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
struct ListArgs {
    /// "screen", "particle", "script", "config" or "policy".
    kind: Kind,
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
struct ReadArgs {
    /// "screen", "particle", "script", "config" or "policy".
    kind: Kind,
    /// File name without its extension; letters, digits, underscore and hyphen only.
    id: String,
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
struct CreateArgs {
    /// "screen", "particle", "script", "config" or "policy".
    kind: Kind,
    /// New file name without its extension.
    id: String,
    /// Complete Jumper config text to write.
    content: String,
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
struct UpdateArgs {
    /// "screen", "particle", "script", "config" or "policy".
    kind: Kind,
    /// Existing file name without its extension.
    id: String,
    /// Exact text returned by read_content; rejects stale edits.
    expected_content: String,
    /// Complete replacement Jumper config text.
    content: String,
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
struct AnalyzeArgs {
    /// Screen or particle effect.
    kind: Kind,
    /// File name without .jmc, used as fallback id.
    id: String,
    /// Complete Jumper config text to inspect. Does not write a file.
    content: String,
    /// Optional .jmp source for screen click checks and timer cost.
    script_text: Option<String>,
    /// Other known screen ids for switchTo checks.
    screen_ids: Option<Vec<String>>,
    /// Players viewing a public screen/effect, or private screen instances; default 10.
    players: Option<u32>,
    /// Simultaneous particle effect launches; default 1.
    launches: Option<u32>,
    /// Also simulate cheaper particle settings and rank their savings.
    include_impacts: Option<bool>,
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
struct AnalyzeSavedArgs {
    /// Screen or particle effect.
    kind: Kind,
    /// Existing file name without .jmc.
    id: String,
    /// Players viewing or using the content; default 10.
    players: Option<u32>,
    /// Simultaneous particle launches; default 1.
    launches: Option<u32>,
    /// Also rank cheaper particle settings.
    include_impacts: Option<bool>,
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
#[serde(rename_all = "snake_case")]
enum ReferenceSection {
    Overview,
    GettingStarted,
    Examples,
    Screen,
    Particles,
    Script,
    Commands,
    Packs,
    Editor,
    Config,
    ScriptPolicy,
}

#[derive(Debug, Deserialize, schemars::JsonSchema)]
struct ReferenceArgs {
    /// Start with overview; then use getting_started, examples, screen, particles, script, commands, packs, editor, config or script_policy.
    section: ReferenceSection,
}

fn result(value: Result<String>) -> CallToolResult {
    match value {
        Ok(text) => CallToolResult::success(vec![ContentBlock::text(text)]),
        Err(error) => CallToolResult::error(vec![ContentBlock::text(format!("{error:#}"))]),
    }
}

fn structured_result(value: Result<Value>) -> CallToolResult {
    match value {
        Ok(data) => {
            let mut response = CallToolResult::success(vec![ContentBlock::text(data.to_string())]);
            response.structured_content = Some(data);
            response
        }
        Err(error) => CallToolResult::error(vec![ContentBlock::text(format!("{error:#}"))]),
    }
}

fn find_analyzer() -> Result<PathBuf> {
    let executable = std::env::current_exe()?;
    let binary_dir = executable
        .parent()
        .context("executable has no parent directory")?;
    for candidate in [
        binary_dir.join("analysis/bridge.mjs"),
        binary_dir.join("../../analysis/bridge.mjs"),
    ] {
        if candidate.is_file() {
            // Windows canonicalize adds a \\?\ prefix that Node does not accept as a script path.
            return Ok(candidate);
        }
    }
    bail!("analysis/bridge.mjs not found next to the binary or in the mcp source tree")
}

fn validate_id(id: &str) -> Result<()> {
    if id.is_empty()
        || id.split('/').any(|part| {
            part.is_empty()
                || !part
                    .bytes()
                    .all(|b| b.is_ascii_alphanumeric() || b == b'_' || b == b'-')
        })
    {
        bail!("id must use safe slash-separated names: ASCII letters, digits, _ or -");
    }
    Ok(())
}

fn validate_content(content: &str) -> Result<()> {
    if content.len() > MAX_CONTENT_BYTES {
        bail!("content exceeds the 1 MiB limit");
    }
    Ok(())
}

fn collect_ids(
    root: &Path,
    folder: &Path,
    prefix: &str,
    kind: Kind,
    ids: &mut Vec<String>,
) -> Result<()> {
    for entry in fs::read_dir(folder)? {
        let entry = entry?;
        let file_type = entry.file_type()?;
        let name = entry.file_name();
        let Some(name) = name.to_str() else { continue };
        if file_type.is_dir() && kind.fixed_id().is_none() {
            let resolved = entry.path().canonicalize()?;
            if resolved.starts_with(root) {
                collect_ids(root, &resolved, &format!("{prefix}{name}/"), kind, ids)?;
            }
        } else if file_type.is_file()
            && entry
                .path()
                .extension()
                .is_some_and(|ext| ext == kind.extension())
        {
            let id = format!(
                "{prefix}{}",
                Path::new(name).file_stem().unwrap().to_string_lossy()
            );
            if kind.fixed_id().is_none_or(|fixed| fixed == id) && validate_id(&id).is_ok() {
                ids.push(id);
            }
        }
    }
    Ok(())
}

impl DisplayLibMcp {
    fn folder(&self, kind: &Kind) -> Result<PathBuf> {
        let folder = self.data_dir.join(kind.folder());
        fs::create_dir_all(&folder).with_context(|| format!("create {}", folder.display()))?;
        let resolved = folder.canonicalize()?;
        if !resolved.starts_with(&self.data_dir) {
            bail!("content folder escapes the configured data directory");
        }
        Ok(resolved)
    }

    fn file(&self, kind: &Kind, id: &str, create_dirs: bool) -> Result<PathBuf> {
        validate_id(id)?;
        if let Some(fixed) = kind.fixed_id() {
            if id != fixed {
                bail!("{} uses the fixed id '{fixed}'", kind.as_str());
            }
        }
        let root = self.folder(kind)?;
        let mut directory = root.clone();
        let mut parts = id.split('/').peekable();
        while let Some(part) = parts.next() {
            if parts.peek().is_none() {
                return Ok(directory.join(format!("{part}.{}", kind.extension())));
            }
            let next = directory.join(part);
            if create_dirs && !next.exists() {
                fs::create_dir(&next).with_context(|| format!("create {}", next.display()))?;
            }
            directory = next
                .canonicalize()
                .with_context(|| format!("resolve {}", next.display()))?;
            if !directory.starts_with(&root) {
                bail!("nested content folder escapes the configured data directory");
            }
        }
        bail!("empty id")
    }

    fn read_file(&self, kind: &Kind, id: &str) -> Result<String> {
        let path = self.file(kind, id, false)?;
        let metadata = fs::symlink_metadata(&path)
            .with_context(|| format!("file not found: {}", path.display()))?;
        if !metadata.file_type().is_file() || metadata.len() > MAX_CONTENT_BYTES as u64 {
            bail!("file must be a regular file of at most 1 MiB");
        }
        fs::read_to_string(&path).with_context(|| format!("read {}", path.display()))
    }

    fn analyze(&self, args: AnalyzeArgs) -> Result<Value> {
        if !matches!(args.kind, Kind::Screen | Kind::Particle) {
            bail!("load analysis supports screen and particle only");
        }
        validate_id(&args.id)?;
        validate_content(&args.content)?;
        let request = json!({
            "kind": args.kind.as_str(), "id": args.id, "content": args.content,
            "scriptText": args.script_text, "screenIds": args.screen_ids,
            "players": args.players, "launches": args.launches,
            "includeImpacts": args.include_impacts.unwrap_or(false),
        });
        let mut child = Command::new("node")
            .arg(&self.analyzer)
            .stdin(Stdio::piped())
            .stdout(Stdio::piped())
            .stderr(Stdio::piped())
            .spawn()
            .context("launch Node.js analyzer; install Node.js 20+ if it is missing")?;
        child
            .stdin
            .take()
            .context("analyzer stdin unavailable")?
            .write_all(serde_json::to_string(&request)?.as_bytes())?;
        let output = child.wait_with_output()?;
        let response: Value = serde_json::from_slice(&output.stdout).with_context(|| {
            format!(
                "analyzer returned invalid JSON: {}",
                String::from_utf8_lossy(&output.stderr)
            )
        })?;
        if response.get("ok").and_then(Value::as_bool) != Some(true) {
            bail!(
                "{}",
                response
                    .get("error")
                    .and_then(Value::as_str)
                    .unwrap_or("analysis failed")
            );
        }
        Ok(response
            .get("result")
            .cloned()
            .context("analyzer result missing")?)
    }
}

#[tool_router(server_handler)]
impl DisplayLibMcp {
    #[tool(description = "List DisplayLib screen, particle, script, config or policy files")]
    fn list_content(&self, Parameters(args): Parameters<ListArgs>) -> CallToolResult {
        result((|| {
            let folder = self.folder(&args.kind)?;
            let mut ids = Vec::new();
            collect_ids(&folder, &folder, "", args.kind, &mut ids)?;
            ids.sort();
            Ok(if ids.is_empty() {
                "No files found".to_owned()
            } else {
                ids.join("\n")
            })
        })())
    }

    #[tool(description = "Read a DisplayLib screen, particle, script, config or policy file")]
    fn read_content(&self, Parameters(args): Parameters<ReadArgs>) -> CallToolResult {
        result(self.read_file(&args.kind, &args.id))
    }

    #[tool(
        description = "Create a DisplayLib screen, particle, script, config or policy file; never overwrite an existing file"
    )]
    fn create_content(&self, Parameters(args): Parameters<CreateArgs>) -> CallToolResult {
        result((|| {
            validate_content(&args.content)?;
            let path = self.file(&args.kind, &args.id, true)?;
            let mut file = OpenOptions::new()
                .write(true)
                .create_new(true)
                .open(&path)
                .with_context(|| format!("create {} (already exists?)", path.display()))?;
            file.write_all(args.content.as_bytes())?;
            Ok(format!("Created {}", path.display()))
        })())
    }

    #[tool(
        description = "Replace a screen, particle, script, config or policy file only if it still matches expected_content"
    )]
    fn update_content(&self, Parameters(args): Parameters<UpdateArgs>) -> CallToolResult {
        result((|| {
            validate_content(&args.content)?;
            let current = self.read_file(&args.kind, &args.id)?;
            if current != args.expected_content {
                bail!("file changed since it was read; read it again before updating");
            }
            let path = self.file(&args.kind, &args.id, false)?;
            fs::write(&path, args.content.as_bytes())
                .with_context(|| format!("write {}", path.display()))?;
            Ok(format!("Updated {}", path.display()))
        })())
    }

    #[tool(
        description = "Parse and inspect screen or particle .jmc text, report diagnostics, load and optional particle optimizations; does not write"
    )]
    fn analyze_content(&self, Parameters(args): Parameters<AnalyzeArgs>) -> CallToolResult {
        structured_result(self.analyze(args))
    }

    #[tool(
        description = "Analyze an existing screen or particle file; uses paired scripts/<id>.jmp if present"
    )]
    fn analyze_saved(&self, Parameters(args): Parameters<AnalyzeSavedArgs>) -> CallToolResult {
        structured_result((|| {
            if !matches!(args.kind, Kind::Screen | Kind::Particle) {
                bail!("analysis supports screen and particle only");
            }
            let content = self.read_file(&args.kind, &args.id)?;
            let script_text = if matches!(args.kind, Kind::Screen) {
                self.read_file(&Kind::Script, &args.id).ok()
            } else {
                None
            };
            let screen_ids = if matches!(args.kind, Kind::Screen) {
                let mut ids = Vec::new();
                let folder = self.folder(&Kind::Screen)?;
                collect_ids(&folder, &folder, "", Kind::Screen, &mut ids)?;
                Some(ids)
            } else {
                None
            };
            self.analyze(AnalyzeArgs {
                kind: args.kind,
                id: args.id,
                content,
                script_text,
                screen_ids,
                players: args.players,
                launches: args.launches,
                include_impacts: args.include_impacts,
            })
        })())
    }

    #[tool(
        description = "Read the DisplayLib guide. Start with overview for project layout and workflow; sections include getting_started, examples, screen, particles, script, commands, packs, editor, config, script_policy"
    )]
    fn get_reference(&self, Parameters(args): Parameters<ReferenceArgs>) -> CallToolResult {
        let source = match args.section {
            ReferenceSection::Overview => include_str!("../AGENT_GUIDE.md"),
            ReferenceSection::GettingStarted => include_str!("../../docs/guide/getting-started.md"),
            ReferenceSection::Examples => include_str!("../../docs/guide/examples.md"),
            ReferenceSection::Screen => include_str!("../../docs/reference/screen.md"),
            ReferenceSection::Particles => include_str!("../../docs/reference/particles.md"),
            ReferenceSection::Script => include_str!("../../docs/reference/script.md"),
            ReferenceSection::Commands => include_str!("../../docs/guide/commands.md"),
            ReferenceSection::Packs => include_str!("../../docs/guide/packs.md"),
            ReferenceSection::Editor => include_str!("../../docs/guide/editor.md"),
            ReferenceSection::Config => include_str!("../../plugin/src/main/resources/config.jmc"),
            ReferenceSection::ScriptPolicy => {
                include_str!("../../plugin/src/main/resources/scripts.jma")
            }
        };
        CallToolResult::success(vec![ContentBlock::text(source)])
    }
}

#[tokio::main]
async fn main() -> Result<()> {
    let data_dir = std::env::args_os()
        .nth(1)
        .context("usage: displaylib-mcp <path-to-content-pack-directory>")?;
    let data_dir = Path::new(&data_dir)
        .canonicalize()
        .context("configured content pack directory must already exist")?;
    let server = DisplayLibMcp {
        data_dir,
        analyzer: find_analyzer()?,
    }
    .serve(stdio())
    .await?;
    server.waiting().await?;
    Ok(())
}
