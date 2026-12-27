# IFS Projects – Developer notes

How the plug-in works and how it is built. For its use, see the [help](https://tools-400.github.io/ifs-projects/help/), for its
installation [README.md](README.md), for plug-ins that add a build tool [EXTENDING.md](EXTENDING.md).

## Setup

* Clone the repository into the RDi workspace. The target platform is the running platform (RDi).
* Plug-ins and features: `IFS Projects Core Plugin` with `IFS Projects Core Feature` is the
  product, `IFS Projects STRPREPRC Plugin` with `IFS Projects STRPREPRC Feature` contributes the
  parser of the `STRPREPRC` headers (package `sources.headers` below). `IFS Projects BUILD Plugin`
  with `IFS Projects BUILD Feature` contributes the parser of the `BUILD` command of Scott Klement,
  `IFS Projects COMPILE Plugin` with `IFS Projects COMPILE Feature` the parser of the `COMPILE`
  command of Alan Campin, `IFS Projects CPLCAS Plugin` with `IFS Projects CPLCAS Feature` the
  parser of the `CPLCAS` command of Denis Robitaille. The parser of a build tool is a feature of its own, so that only the build tools, that are used,
  are installed and the Eclipse Marketplace can offer them as optional. `IFS Projects iAgentBridge
  Plugin` with `IFS Projects iAgentBridge Feature` adds the tools of AI agents to the MCP server of
  iAgentBridge, `IFS Projects iAgentBridge Help Plugin` in the same feature the help of its
  preference page to the help of iAgentBridge, see [iAgentBridge](#iagentbridge). Their feature has
  an update site category of its own, so that selecting the category *IFS Projects* does not
  require iAgentBridge. They require the projects `iAgentBridge Core Plugin` and `iAgentBridge Help
  Plugin` (1.1.0 or later) of the repository `iagentbridge-plugin` in the workspace or in the
  target platform. The launch configurations of IFS Projects and those of iAgentBridge contain them.
  `IFS Projects Help Plugin` (`de.tools400.ifsprojects.help`) with `IFS Projects Help Feature` is the
  help in RDi: the English pages in `html/` and `toc/`, the German ones in `nl/de/html/` and
  `nl/de/toc/`, and in `image-scripts/` the scripts of the images of the pages. Both languages are
  changed together. The build creates the web help from the English pages with `iSphere Help Builder`
  of the repository `isphere-plugin`.
  A new project has to be added to `build.projects` of
  `build/IFS Projects Build/build/build.properties` and to the launch configurations of IFS Projects
  and of iAgentBridge, a new feature also to `site.xml` of the update site.
* Java 8 byte code, so that the plug-in runs in RDi 9.6.
* Launch configurations for RDi 9.6, 9.8 and 9.9 (German and English): one project per RDi version,
  `eclipse/IFS Projects Launches (RDi 9.6)`, `(RDi 9.8)` and `(RDi 9.9)`, because the selected
  bundles and the VM arguments depend on the version. Import only the project of the running RDi
  version, then *Run Configurations* does not show the configurations of the other versions (closed
  projects are filtered, too). Only the plug-ins of IFS Projects come from the workspace. Those of
  iAgentBridge, iSphere, iRPGFormatter and iRPGUnit come from the target platform, also when their
  projects are open: a build of them does not change a running test instance. Select only plug-ins,
  that are installed in that RDi version. The configurations contain iAgentBridge with its UI tools
  (`-Diagentbridge.uiTools=true`), so that Claude Code can test a change in the test instance, and
  set `-Diagentbridge.port=39596`, `39598` or `39599`. Every plug-in has ports of its own, so that
  test instances of different plug-ins run at the same time. `plugin_customization.ini` turns off
  the search of iSphere for updates, whose dialog would block the UI tools. VM arguments of the 9.9
  configurations:
  * `-Dcom.ibm.cic.licensing.p2.home.dir=C:\ProgramData`: without it the license check of the
    IBM i connection fails (RDi 9.8 has it in `config.ini`).
  * `-Declipse.bundle.setTCCL=false`: PDE adds `-Djava.security.manager=allow` on Java 17 and
    later, so that Java 21 runs the common `ForkJoinPool` in threads that forbid
    `setContextClassLoader()`. Without the option, Equinox cannot activate a bundle whose first
    class is loaded in such a thread, e.g. `org.eclipse.ltk.core.refactoring` by LSP4E, when an
    editor is opened: `SecurityException: setContextClassLoader`, then `NoClassDefFoundError`,
    and the Java perspective does not open. Auto-start of single bundles is not enough, LSP4E
    loads several of them. RDi itself does not allow the security manager.
  * `-Djavax.net.ssl.trustStoreType=Windows-ROOT` and `-Djavax.net.ssl.trustStore=NONE`, as in
    `RDi.ini`: the test instance trusts the certificates of Windows. Without them a secure connection
    to an IBM i with a certificate of a company fails: `PKIX path building failed`.
* Unit tests: the fragments `eclipse/IFS Projects JUnit` (core plug-in),
  `eclipse/IFS Projects STRPREPRC JUnit`, `eclipse/IFS Projects BUILD JUnit`,
  `eclipse/IFS Projects COMPILE JUnit` and `eclipse/IFS Projects CPLCAS JUnit` (the plug-ins of the
  build tools), `eclipse/IFS Projects iAgentBridge JUnit`, *Run As > JUnit Test*, in RDi 9.8 with
  Java 11, in RDi 9.9 with Java 17 or later. The bundles of RDi 9.8 are Java 11 class files; with
  Java 8 (e.g. the J9 of RDi 9.6) the tests that load Eclipse classes fail with
  `UnsupportedClassVersionError`. The launch configuration `JUnit Tests (IFS Projects)` in the
  launch project of each RDi version runs the tests of the core plug-in with the right Java, also
  with `run_tests` of iAgentBridge.
* Update site: *Build All* in `eclipse/IFS Projects Update Site/site.xml`.
* Release: `build/IFS Projects Build/build/build.xml` (same script as iSphere, iRPGUnit and
  JCRCMDS, settings in `build.properties`). Update site and home page go to `docs/` of the
  repository `ifs-projects` (GitHub Pages).

## Architecture

Packages below `de.tools400.ifsprojects`:

| Package | Content |
|---|---|
| `subsystem` | Subsystem *IFS Projects*. Delegates its filter strings (`/directory/*`) to the IFS subsystem of IBM instead of extending it. Connector service from `ToolboxConnectorServiceManager`. |
| `terminal` | `ITerminalLauncher`, the only interface the handlers know. `launch()` returns an `ITerminalCommandLine`, which tells whether the session has been closed since. Backends come from the extension point `terminalLaunchers`; the available one with the highest priority is used. |
| `terminal.tm` | Backend for the TM Terminal of RDi 9.6 - 9.9: a view around `TerminalViewControlFactory.makeControl()`. `TmTerminalView` with `TerminalActionGroup` (actions), `TerminalRequestMemento` (restore) and `SessionNames` (names and order of the sessions), `TerminalSession` with `TerminalKeyHandler` (keys); calls, that differ between the TM versions, in `TmCompatibility`. The SSH connector is created from the extension registry, because extension points and connector IDs differ between the TM versions. A backend for `org.eclipse.terminal.*` can be added as a separate bundle. |
| `build` | Terminal: `TerminalBuildCommands`, `TerminalBuildJob`. RSE job: `RseBuildCommands`, `RseBuild` (the build without UI: script, output, exit code, events, cancel; also used by `api.FileCompiler`), `RseBuildJob` (the job of the menus: *Commands Log* with `CommandsLog` and `LogLines`, *Error List*). Both: `BuildEvents`, the errors are shown by `errorlist.ErrorList`. `BuildCommands`: build and compile command of `iproj.json` or of the preferences, with the placeholders of the compile command. Started by `handlers.BuildLauncher` (build mode of the preferences) via `handlers.TerminalBuildLauncher` or `handlers.RseBuildLauncher`. |
| `syntaxcheck` | `SyntaxCheckCommands`, `SyntaxCheckRunner`, `SyntaxCheckJob`. Started by `handlers.SyntaxCheckLauncher` (context menu and LPEX action `lpex.CheckSyntaxAction`). `SyntaxCheckRunner.check()` runs the check without UI, also for `api.FileCompiler`. |
| `api` | Exported API for other plug-ins: `FileCompiler` uploads a local IFS project and compiles a file or checks its syntax like *Build on IBM i* and *Check Syntax*, without dialogs; `CompileResult`, `CompileException`. See [iAgentBridge](#iagentbridge). |
| `remote` | `RemoteJobs`: IBM Toolbox helpers of build and syntax check, paths in the IFS. `RemoteSession`: copy of the system object of RSE for a job, with its command call and temporary files, closed with try-with-resources. |
| `errorlist` | `ErrorList`: shows the events of builds and syntax checks in the *Error List* view of RDi (parser and view of RDi); the local events file is written in a workspace job, the view is updated in a UI job. `EventsFiles`: content of events files. |
| `ibmi` | Syntax of the IBM i, without dependencies on the other packages except `utils`: `ClCommands` (CL literals, object names, paths of libraries, files and members), `PaseCommands` (shell quoting, names and export of variables, placeholders, `QP2SHELL2`), `IfsPaths`. |
| `rse` | RSE helpers: `RseSelections` (host and directory of the selection, resource of the workspace of a selection of *Local Files*), `RseConnections` (lookup of a connection), `RseTerminalRequests` (terminal request of a connection, may prompt for the user ID), `IfsFilterStrings`, `RemoteEditors`. |
| `local` | Local IFS projects: `LocalProject` (settings, `iproj.json`), `Deployment` (upload), `DeployManifest`, `SourceMapping`, `EventsFileMapper`. The launchers pass the `SourceMapping` through the builds to `errorlist.ErrorList`. |
| `decorators` | `IfsProjectDecorator`: lightweight decorator (overlay `icons/ovr16/ifsprj_ovr.png` at the top right and a suffix) of local IFS projects (`IProject`, directory and directory filter of *Local Files*) and of the directories of IFS projects in the IFS subsystem of IBM (directory and directory filter); the filters of the subsystem *IFS Projects* keep their project icon. Updated, when projects are added, removed, opened, closed or moved, on events of the RSE model and by `LocalProject.configure()`, because a persistent property sends no resource change event. `IfsProjectDecorations`: the suffixes, without Eclipse types. |
| `project` | `iproj.json`: `IProjConfig`, `IProjValues` (values with resolved variables), `IProjFileStore` (IFS). `EnvironmentVariables`, `BuildTool` (also `hasMakeCharacters`: `$` and `#`). `ProjectFiles` and `IgnoreRules`: the files of the upload and of the export. `GitIgnoreEntries`: the entries of `.gitignore` in groups with a comment for a new file, that the local wizards (`.project`) and the migration (also the output of TOBi, `.env` and `.itest`) add, if the rules of the file do not ignore them yet. `.settings` is not among them: it holds the encoding, which determines the CCSID of the upload. The entries are written without a trailing slash like IBM i Project Explorer, whose *Create iproj.json* compares lines literally; the check knows which entries are directories. `isInGitWorkingCopy()` presets the option of the local wizards. `IfsProjectCreator`: directory, `iproj.json` and filter of a new IFS project. |
| `project.propertypages` | `AbstractIProjPropertyPage` and `AbstractEnvironmentPropertyPage` for IFS projects and local IFS projects. `LocalProjectSettingsGroup` for property page and wizards of local IFS projects. `IProjToolTips` for property pages and wizards. |
| `project.wizards` | `IProjDefaultsGroup` (new `iproj.json`) for all wizards. `AbstractLocalIfsProjectWizard` creates the local IFS project for *New* and *Import* (undoable); both end with `NewLocalIfsProjectWizardPage`, whose option *Add .project to .gitignore* is preset once per location. *Import* uses an existing `.project` like *Existing Projects into Workspace*. |
| `sources` | Members and stream files, independent of the direction of a conversion: `SourceTypes` (extensions of TOBi, copy books `<type>inc`, default source files), `MemberText` (comment block `%METADATA`/`%TEXT` of `makei cvtsrcpf --text`: read and insert), `IncludeConverter` (converts a source line by line) with `RpgLineConverter`/`RpgIncludeDirective` (columns, `**FREE`, compile-time data) and `ClLineConverter` (labels, comments, continuation lines). `RpgSqlStatements`/`RpgSqlIncludeDirective`: the `EXEC SQL INCLUDE` statements, which may span several lines, searched before the conversion; `RpgLineConverter` writes a converted statement as a block with its first line and drops its further lines (a line converter, that returns `null`). |
| `sources.headers` | The header of a build tool in the first lines of a source, e.g. of `STRPREPRC`. `ISourceHeaderParser` finds the commands of one build tool, `CreateCommand` parses a CL command (name without its library, keyword parameters, nested parentheses and quoted strings), `QuotedStrings` skips a quoted string, e.g. to find the end of a command outside of literals, and `HeaderLines` returns the first 100 lines of a source without trailing blanks, both for the parsers, which cannot use the package `utils`, because it is not exported; `SourceHeader` answers what the migration needs (`isModule()`, `getIncludeFile()`) from the last command, whose name starts with `CRT`, because a header, that creates modules, binds them afterwards. `SourceHeaderParsers` calls the parsers of the extension point `sourceHeaderParsers` by their priority; the first one, that finds a header, wins. The split follows the fact, that only the markers of a header differ between the build tools (`>>CRTCMD<<` and a semicolon of `STRPREPRC`, `*>` and a trailing `-` of the `BUILD` command of Scott Klement, `*_>` and a trailing `+` of the `COMPILE` command of Alan Campin, `*%%%` and a `#` of the `CPLCAS` command of Denis Robitaille), the CL commands themselves do not. Exported, like `terminal`. `getContributions()` returns all installed parsers with their ID and name (`Contribution`), e.g. for the preference page; `getEnabled()`, which the migration uses, leaves out those of `Preferences.getDisabledSourceHeaderParsers()`. The *disabled* IDs are stored, so that a parser, that is installed later, is used at once instead of being silently inactive. Without a parser a source has no header (`SourceHeader.NONE`) and the migration works as before, it just knows less about the sources. |
| `buildcmd` | Plug-in `IFS Projects BUILD Plugin`: `BuildCommandHeaderParser` reads the commands behind `*>`, which may stand anywhere in a line, up to the optional `<*` outside of a quoted string or to the end of the line. A line, that ends with `-`, is continued by the next line, which repeats `*>`; the prefix `IGN:`, with which the build tool ignores a failing command, is removed. The package is not called `build`, because the core plug-in already has one. Its priority is 90, below `STRPREPRC`: the marker is two characters only, so a fixed form `STRPREPRC` header written as `*>>CRTCMD<<` contains it, too, and has to be read by its own parser first (verified). |
| `compile` | Plug-in `IFS Projects COMPILE Plugin`: `CompileHeaderParser` reads the commands behind `*_>`, which may stand anywhere in a line, up to the end of the line; the `*/` of a CL comment at the end of a line is removed. A line, that ends with `+` or `-`, is continued by the next line, which repeats `*_>`; like in CL, `+` skips the leading blanks of the next line. The substitution variables `@1` - `@15` are returned as `&1` - `&15`, so that `SourceHeader` recognizes a library, that is a variable. Its priority is 80, the lowest: no other header contains its marker. |
| `cplcas` | Plug-in `IFS Projects CPLCAS Plugin`: `CplCasHeaderParser` reads the lines with `*%%%`, which stands in columns 7 - 10, but is searched anywhere in a line. The character behind it is a flag: a blank is followed by up to 50 characters of the command (the frame of a comment block behind them is ignored), `#` ends a command, `&` ends the last command and the header, `*` is a comment and `@` (run again for further libraries) is ignored. The parts of a command are joined with a blank; a line without the marker ends the command. The substitution variables `%LIBO`, `%LIBS`, `%FIC`, `%MBR` and `%OBJ` are returned with `&`. Its priority is 70, the lowest: no other header contains its marker. |
| `iagentbridge` | Plug-in `IFS Projects iAgentBridge Plugin`: the tools `IfsProjectsCompileTool` and `IfsProjectsCheckSyntaxTool` with `AbstractFileCompilerTool`, `AgentSettings`, `EventsFileMessages`, `CompileReport` and `Watchdog`; the package `iagentbridge.ui` has the preference page and the property page. See [iAgentBridge](#iagentbridge). |
| `strpreprc` | Plug-in `IFS Projects STRPREPRC Plugin`: `StrPrePrcHeaderParser` reads the commands behind the tags `>>CRTCMD<<` of the first 100 lines. A command ends with a semicolon, a line, that ends with `+` or `-`, is continued by the next line of the header, from which the comment characters are removed (`//`, `*` of fixed format, `/*` of CL, `--` of SQL, and the `*/` at the end of a line). A line, that is no comment, that starts with `**` (`**FREE`, compile time data) or that contains another tag ends the command, so that a header without a semicolon does not swallow the source. |
| `export` | Export to a library: `ExportMapping` (stream file to member), `IncludeResolver` and `ExportIncludeConverter` (`RpgIncludeConverter`, `ClIncludeConverter`), `SourceCheck`, `LibraryInfo`, `ExportPlan` (preview) computed by `ExportAnalyzer`, `ExportSettings`, `SourceTypeProposals` (proposed further source types), `ExportCommands`, `ExportJob`. The project is an `ExportSource`: `IfsProjectExportSource` or `local.LocalProjectExportSource`. |
| `export.wizards` | `ExportToLibraryWizard` with `ExportSettingsWizardPage` and `ExportPreviewWizardPage`, which opens `SourceTypesDialog`. Started by `handlers.ExportIfsProjectHandler` and `handlers.ExportLocalProjectHandler`. |
| `migration` | Migration of source members into a new IFS project: `SourceFileCatalog` (SQL catalog) with `SourceFile` and `SourceMember`, `MigrationMapping` (member to stream file), `MemberIncludeConverter` (`RpgMemberIncludeConverter`, `ClMemberIncludeConverter`), `IncludeStyle`, `MigrationSettings`, `MigrationPlan` (preview) computed by `MigrationAnalyzer`, whose items carry the header of their build tool (`Item.getHeader()`, see `sources.headers`), `TobiBuildFiles` (`.ibmi.json`, `Rules.mk`), `MigrationFiles` (all files to write, `.gitignore` last) and `MigrationJob`. |
| `migration.wizards` | `MigrateToIfsProjectWizard` with `SourceFilesWizardPage`, `MigrationPreviewWizardPage` and `project.wizards.NewIfsProjectWizardPage`. Started by `handlers.MigrateSourceFilesHandler` on a library or on source files. |
| `preferencepages` | `IfsProjectsPreferencePage` (build) with the sub-pages `SshTerminalPreferencePage`, `MigrationPreferencePage` and `ExportPreferencePage`. Field editors `EnvironmentVariablesFieldEditor` and `CcsidFieldEditor`. `MigrationPreferencePage` is no field editor page: it shows the installed header parsers in a `swt.CheckboxTableGroup`, or a hint, if none is installed. |
| `dialogs` | `SelectIfsDirectoryDialog`, `ToolTipInputDialog`. `OverwriteQuery` (Yes, Yes To All, No, No To All, Cancel) with `OverwriteQueryDialog` and `RememberingOverwriteQuery`, which remembers the answers '... To All' for a job. `JobSummary`: message and errors at the end of the export and of the migration. `SourceViewDialog`: the source, that the export or the migration would write, on a double-click in the preview. The file or the member does not exist yet, so no editor can open it; the dialog therefore uses the viewer of the text editors (`SourceViewer` with `LineNumberRulerColumn` and the text font of JFace), the action of the editors for the search (`FindReplaceAction` with its constructor for dialogs, on the button and on Ctrl+F; its Replace part is disabled, because the read-only viewer reports `isEditable() == false`) and the compare viewer of the platform (`TextMergeViewer`, read-only) for the second tab. Hence the bundles `org.eclipse.jface.text`, `org.eclipse.ui.workbench.texteditor` and `org.eclipse.compare`, which RDi 9.6 - 9.9 all contain. The search works on both tabs. On the comparison tab, the target comes from `TextMergeViewer.getAdapter(IFindReplaceTarget.class)` and follows the pane with the focus, therefore the dialog sets the focus into the viewer, when the tab is selected; without it the target is empty and the search finds nothing. Ctrl+F is bound in the context *In Windows* only, which is not active while the shell of a dialog is active, unlike Copy and Paste (*In Dialogs and Windows*); the dialog therefore catches the key with a filter of the display, limited to its own shell, like `terminal.tm.TerminalKeyHandler`. A binding of its own in `plugin.xml` would apply to all dialogs of the workbench and would depend on the key binding dispatcher, which `TerminalKeyHandler.updateKeyCapture()` disables while the terminal has the focus. |
| `swt` | `ToolTips` and `CcsidCombo` (CCSID of new source files, used by the preferences, the export and the migration). `CheckboxTableGroup`: table with checkboxes and the buttons *Select All* and *Deselect All*. `TableToolTips`: tool tip per row as JFace tool tip, because the tool tip text of a table does not show on Windows. |
| `utils` | `PlatformUtils`: shell of the active workbench window, the parent of the dialogs of jobs. `StringUtils`: `trimToNull`, `isBlank`, `nullToEmpty`, `containsLineBreak`, `indexOfNonBlank`, `trimRight`, `padRight`. |

The `*Commands` classes have no RDi dependency. Neither have the package `sources`, `ExportMapping`,
`IncludeResolver`, the include converters, `SourceCheck`, `ExportPlan`, `MigrationPlan`,
`TobiBuildFiles`, `MigrationFiles`, `IgnoreRules` and `GitIgnoreEntries`, which only use IBM Toolbox
for Java or no library at all. The one exception is
`sources.headers.SourceHeaderParsers`: it reads the extension registry and the preferences, and it
logs a parser, that throws, with `IfsProjectsPlugin`. A unit test must therefore not make it log:
loading `IfsProjectsPlugin` pulls in `org.eclipse.core.runtime.Plugin`, which fails in a plain
JUnit run with `SecurityException: signer information does not match`, because signed and unsigned
jars of that package are on the class path of RDi. Everything the migration itself calls -
`parse()` with its parsers - works without the platform.

## IBM i

* Upload, builds over RSE, syntax check and the polling of terminal builds use IBM Toolbox for
  Java with a copy of the RSE system object. Commands run in a remote command server job of
  their own.
* All files are stored below `<home>/.ifsprojects` (`HOMEDIR` of the user profile, retrieved once
  per system and user):
  * `tmp`: `ifsprojects.sh` and the temporary files `ifsprojects_<id>.*`, deleted after 24 hours.
  * `builds/<project>`: default deploy directories of local IFS projects.

## SSH terminal

* The VT100 terminal and the SSH connector (JSch) of the Eclipse TM Terminal, which is part of
  RDi 9.6 - 9.9. The plug-in provides the view: session list, restore, reuse, sending command
  lines.
* Keys: a display filter of `TerminalKeyHandler` handles Ctrl+C (copy the selection and clear it),
  Ctrl+V, Shift+Page Up/Down and Ctrl+Shift+Home/End before TM. The TM bindings (Ctrl+Shift+C/V,
  Ctrl+Insert/Shift+Insert) still work. On macOS, Ctrl+C and Ctrl+V go to the shell.
* A connected terminal with the focus receives all keys, not the key bindings of the workbench.
  RDi 9.9 does so only while the mouse pointer is over the terminal;
  `TerminalKeyHandler.updateKeyCapture()` makes it follow the focus.
* RDi 9.9 stops the display updates on disconnect and does not restart them on reconnect;
  `TmCompatibility.restartDisplayUpdates()` does.
* Shutdown: unless *Restore terminals after a restart* is set, `TmTerminalLauncher` closes the
  sessions. The view stays open, so that the workbench restores it like other views. Password and
  command are never saved. Name and instance number of a session are saved, so that a restored
  session keeps its name, e.g. `X (2)`, also if a renamed session precedes it in the list.
* Clear (toolbar and context menu) keeps the line of the cursor, usually the prompt, see
  `TmCompatibility.clearTerminal()`.

## Build in the terminal

The terminal does not report the end of a command. Therefore the command is wrapped in a subshell,
which writes marker files:

```
cd <project> && <exports> && ( _ifsp=<id>; . '<home>/.ifsprojects/tmp/ifsprojects.sh'; <command>; _ifsp_end $? )
```

* The shell of the terminal parses the command, so its aliases, functions and variables work.
  `cd` and the exports stay in effect.
* Start file: process ID of the subshell; its modification time is the start time. Exit code file:
  written at the end and by traps (129 terminal closed or connection lost, 130 Ctrl+C, 143
  SIGTERM).
* Not usable: `; echo $? > file` (bash skips it after Ctrl+C) and an EXIT trap (bsh does not run
  it in a subshell, bash and ksh report 0 after a signal). Verified with bash, ksh and bsh.
* A job (*Progress* view) polls the marker files every second. It ends, if
  * the terminal is closed before the start file exists (the shell has not read the command),
  * the command has not started after 60 seconds (e.g. missing directory, input on the prompt
    line),
  * the subshell is gone without exit code file (`kill -9`; checked every 30 seconds with `ps -p`
    via `QP2SHELL2`).

  Canceling the job only stops waiting. Ctrl+C in the terminal interrupts the build.
* While the job waits, the next build of the project opens a new terminal: the busy shell would
  read the command only after the running one and discard it after Ctrl+C. Verified with bash,
  ksh and bsh.
* Builds reuse only build terminals (reuse key `build:<connection>:<directory>`, which is saved with
  the terminals), never terminals of the user. A disconnected build terminal is connected
  again and receives the command, once the shell is ready.
* `ifsprojects.sh` is kept and only written, if it is missing or differs. The job deletes the
  marker files.
* A command that contains a comment (`#` at the beginning of a word) or ends with `&` or `|`
  cannot be wrapped. It runs unchanged, without *Error List*.

## Build in a job of the RSE connection

* No SSH login: `QP2SHELL2` starts `/QOpenSys/pkgs/bin/bash` (else `/QOpenSys/usr/bin/sh`). The
  job has no `HOME`, so the script exports it and runs `/QOpenSys/etc/profile` and
  `.bash_profile`/`.profile` like a login shell, so that `makei` and `gmake` are found. Then it
  runs `cd <project> && <exports> && <command>`.
* The output goes to a log file in `<home>/.ifsprojects/tmp`, which is read every 500 ms and
  written line by line to the *Commands Log* view (`QSYSCommandSubSystem.logExplanation()`).
  `QP2SHELL2` does not return the exit code, so the script writes it to a file.
* Afterwards the *Error List* shows the events files changed since the start: `.evfevent/` of the
  project (TOBi), otherwise the members of `EVFEVENT` in `objlib` or `curlib` of `iproj.json`
  (gmake).
* Builds of the same project run one after the other.
* *Cancel*: the script writes the process ID of the shell to a file. A second job collects the
  shell and all its descendants with `ps` and ends them with `kill -TERM` (`makei`, `make`, the
  `system` calls of the compiles, which run in jobs of their own). A running compile is aborted;
  TOBi may leave `.Rules.mk.build` in the project directory.

## Syntax check

*Check Syntax* compiles an RPGLE or SQLRPGLE stream file with `OPTION(*EVENTF)` and shows the
events file in the *Error List*.

* The job is set up like a TOBi build: current directory = project directory, `setIBMiEnvCmd`,
  `curlib`, `preUsrlibl`, `postUsrlibl` (`&NAME` resolved from the environment variables).
  `includePath` (relative to the project directory) is passed as `INCDIR`.
* RPGLE: `CRTBNDRPG ... DFTACTGRP(*NO)`, for `NOMAIN` sources `CRTRPGMOD`, with
  `OPTION(*NOGEN *EVENTF)`: no object is created.
* SQLRPGLE: `CRTSQLRPGI OBJTYPE(*MODULE) RPGPPOPT(*LVL2)` into `QTEMP`. `*NOGEN` would skip the
  RPG compiler, `COMPILEOPT('OPTION(*NOGEN)')` fails with CPD0042. `RPGPPOPT(*LVL2)` makes the
  host variables of copy books known to the precompiler. RNF1324 (DFTACTGRP not allowed for
  modules) is removed from the events file.
* UTF-8 sources need `TGTCCSID(*JOB)` and `CVTCCSID(*JOB)` (RNS9339, SQL8032).
* Unsaved changes are saved first, if the user agrees. The check waits until RSE has uploaded the
  file.
* The events file is copied to `<home>/.ifsprojects/tmp`, read and deleted (`RemoteSession.readMember()`). As in RDi, its local
  copy is stored in the project `RemoteSystemsTempFiles` (folder `IFSProjects`), one file per
  stream file, so that a new check replaces its table in the *Error List*. RSE does not upload it,
  because it has no remote file properties.
* The project must not be hidden: the view finds new markers via resource deltas, which skip
  hidden resources. As in RDi, the view is opened before the markers are created; otherwise a new
  view asks whether to change the message style.
* `EventsFileParser` and `QSYSErrorListViewPart` of RDi exist in RDi 9.6 - 9.9.
* LPEX user action: the plug-in does not change the LPEX profile. It only contributes to the
  extension point `com.ibm.lpex.preload`, so that LPEX can load its classes.

## Local IFS projects

* Settings and environment variables (per connection) are persistent properties of the project
  (at most 2048 characters each), not in `.project` or `.settings`, because they are user
  specific. Their keys contain the name of the connection: when it is renamed,
  `IfsProjectSubSystem.renamingConnection()` moves them to the new name (open projects only).
* The plug-in does not tell the LPEX editor the connection of a local source. RDi uses the connection
  of its preference page *Program Verifiers* (group *Local Files*, preference `Verifier_Connection` of
  `com.ibm.etools.iseries.edit`) for all local sources of the workspace. If that connection does not
  exist, e.g. because it has been renamed, RDi asks for it (*Remote System Connection*) and stores the
  selected one. A factory of the extension point
  `com.ibm.etools.systems.editor.remoteResourcePropertiesExtender` could set the connection per
  project, but if RDi does not know the CCSID of the server job yet and the connection is not
  connected, RDi 9.6 disables the RPG parser and RDi 9.8 hangs (`ISeriesEditorUtilities.getCCSID()`).
* Upload: the project is refreshed first, so that changes made by git are uploaded. A manifest in
  the state location of the plug-in (`deploy/<SHA-1 of connection, deploy directory and
  project>.manifest`) records size, modification time, CCSID and MD5 hash of each file. A file is
  uploaded again, if one of them has changed; if only size or time differ, the hash decides (e.g.
  after `git checkout`).
* Delete: files of the manifest that are gone or excluded now are deleted in the deploy
  directory, and so are directories that become empty. Deletes run first, because a file renamed
  in case only is the same stream file. Other files, e.g. the output of TOBi, are never deleted.
* `.ifsprojects-deploy` in the deploy directory contains the token of the manifest. A new token is
  written before the directory is changed. If the tokens differ (another workspace, Code for
  IBM i, someone else), the manifest is not trusted and all files are uploaded.
* If they match, the stream files are listed (one list operation per directory) and compared with
  size and modification time of the last upload. Files changed in the IFS are overwritten or
  deleted, if the user agrees; *No* cancels the upload. Missing stream files are uploaded again.
  Verified: `listFiles()` returns size and modification time (milliseconds) like a direct access.
* Excluded: the files of `.deployignore` or, if it does not exist, `.gitignore` of the project
  directory (git syntax: `#`, `!`, trailing `/`, leading or inner `/`, `*`, `?`, `[...]`, `**`;
  ignore files in subdirectories are not read). Never uploaded: derived, team private and hidden
  resources, `.git`, `.project`, `.settings`, `.deployignore`, `.gitignore` (like Code for IBM i:
  nobody reads it in the deploy directory), `.ifsprojects-deploy` and the output directories of
  TOBi `.logs`, `.evfevent`, `.deps`.
* The bytes are copied unchanged. A new stream file gets the CCSID of the local encoding (UTF-8
  1208, windows-1252 1252, ISO-8859-1 819, ISO-8859-15 923, US-ASCII 367, otherwise 1208); a
  stream file with another CCSID is replaced. The modification time is the upload time, so that
  make rebuilds every uploaded change. Verified: CCSID and bytes of new, overwritten and replaced
  files.
* Errors: `local.EventsFileMapper` replaces the paths of the deploy directory in the events files
  by `/<project>/<relative path>` (FILEID length adjusted, FILEIDCONT merged, case ignored,
  because the compilers write e.g. `/home/Jsmith`) and sets the marker attribute `projectName`.
  Then the *Error List* opens the local file in LPEX
  (`ISeriesCompileEditManager.getOtherProjectFileEditor()`, RDi 9.5 - 9.9). Other files, e.g.
  system include files, keep their IFS path.
* Limitation of RDi: the LPEX outline does not find copy books in the `includePath` directories
  (`/COPY file ... not available`); compile and syntax check are not affected. The RPG parser
  searches a relative `/copy` in the current directory of the IFS subsystem, the global include
  directories (*Preferences > Program Verifiers > ILE RPG*), `RPGINCDIR` of the RSE job, the
  directory of the source and, for local files, the directory of the source in the project and
  the root of referenced projects. There is no per-project setting that the plug-in could fill.
  According to the code of RDi 9.8 (not tested), the outline finds `/copy inc/name.rpgleinc` of a
  source in the project directory.

## iAgentBridge

`api.FileCompiler` runs the upload and the compile of the menus for other plug-ins, without UI:

* `compile()` and `checkSyntax()` block and must not be called in the UI thread. They upload the
  changes with `Deployment.deploy()`, which holds the rule of the refresh of the project and of
  its deploy directory, so that an upload of the menus does not run at the same time; canceling
  the wait for the rule cancels the upload. Then `compile()` runs `build.RseBuild` (created by
  `RseBuild.create()` like for the menus) under `RseBuild.getRule()`, so that builds of the same
  project run one after the other like with `RseBuildJob`, and `checkSyntax()` runs
  `SyntaxCheckRunner.check()`.
* No dialog: the system object comes from `IToolboxSessionProvider.getAS400()` of the connector
  service of the connection, which does not connect. `IBMiConnection.getAS400ToolboxObject()`
  would connect a disconnected connection and ask for the password. A conflict of the upload is
  answered with *No*, and the `CompileException` names the changed files.
* The events are mapped by `local.EventsFileMapper` like in a build; `CompileResult.getLocalFiles()`
  returns the local paths of the mapped files of the project.

`IFS Projects iAgentBridge Plugin` contributes the tools to the extension point
`de.tools400.iagentbridge.core.plugin.tools` (see `EXTENDING.md` of iAgentBridge):

* `AbstractFileCompilerTool` maps the path to a file of a local IFS project
  (`IWorkspaceRoot.findFilesForLocationURI()`), checks `AgentSettings` and the editors with unsaved
  changes (in the UI thread) and runs `FileCompiler` in a job with `ToolJobs.runAndWait()` of
  iAgentBridge 1.1.0, so that the *Progress* view shows it and the user can cancel it. For
  `ifs_projects_compile`, a `Watchdog` cancels the job after `timeoutSeconds`, like the user.
* `AgentSettings`: the switch is the preference `compileAllowed` of the plug-in in the instance
  scope (the workspace), the approval the persistent property `approved` of the project. Neither is
  stored in the project directory, so that neither a clone nor a change of the project files
  approves a project. They protect against an unintended use, not against an agent, that may write
  any file, e.g. the preferences in `.metadata` of the workspace.
* `EventsFileMessages` reads the events with `EventsFileParserCore` of RDi (bundle
  `com.ibm.etools.iseries.toolbox`), whose `getAllErrors()` maps the lines of the source, that the
  SQL precompiler has created in `QTEMP`, back to the lines of the SQLRPGLE source.
  `EventsFileMessages` and `CompileReport` (the JSON of the result) have no Eclipse types; the
  tests of `IFS Projects iAgentBridge JUnit` use events files of TOBi in `test/data`.

`IFS Projects iAgentBridge Help Plugin` hooks the help page of the preference page
(`html/reference/preferences_ifsprojects.html`, German in `nl/de/`) into the help of iAgentBridge,
at the anchors described in `EXTENDING.md` of iAgentBridge:

* `toc/toc_reference.xml` and `toc/toc_gettingstarted.xml` link the topic *IFS Projects* to the
  anchors `preferences` of the tables of contents of the same names. The topic has the same label
  in both languages, so there are no copies in `nl/de/toc`.
* `contentExtension.xml` inserts the row `ifsprojects` of
  `nl/de/html/reference/preferences_pages.html` into the table of subpages of the page
  *Preferences* of iAgentBridge. Eclipse does not change relative links of inserted content, so the
  link of the row is relative to that page.
* The page links the stylesheet and the pages of iAgentBridge with
  `PLUGINS_ROOT/de.tools400.iagentbridge.help/...`. Its copyright comes from `html/copyright.html`
  of the plug-in, whose version the build sets.
* The page has its place only in the help of iAgentBridge, so the plug-in requires
  `de.tools400.iagentbridge.help`.

## Export to a library

*Export to Library...* copies the source files of an IFS project or a local IFS project into
source members, e.g. for a change management system. The facts below were verified on the IBM i.

* The wizard lists the files of the project once (`ExportSource.listFiles()`), reads each exported
  file once (`readFile()`), also when a further source type adds files, and the library for every
  new library name (`LibraryInfo`). Then it computes the `ExportPlan` in memory; deselecting a file
  computes it again. The job exports exactly the content of the plan.
* Files: IFS projects are listed with `IFSFile.listFiles()` and read with the CCSID of the stream
  file. Local IFS projects are refreshed and read from the workspace. Both skip the files that the
  upload skips (`ProjectFiles`, `IgnoreRules`). The deploy directory of a local IFS
  project is only used to resolve absolute include paths and `includePath`; it is not changed.
* Encodings (`sources.TextEncoding`): stream files with UTF-8 or a single-byte ASCII CCSID (1208,
  819, 923, 1252, 367) and all files of local IFS projects are read as bytes and decoded by the
  plug-in, other CCSIDs by IBM Toolbox for Java. Bytes, that are invalid in the encoding, are
  decoded with the encoding of an XML declaration, if it has one and it decodes them, e.g. a file
  with ISO-8859-1, that has been copied into the IFS with CCSID 1208; otherwise they become U+FFFD,
  which the plan reports as `INVALID_BYTES` instead of `UNMAPPABLE_CHARACTER`. The reader of IBM
  Toolbox for Java lost the next character, too (`Änderung` became `derung`).
* `ExportMapping` exports the files with an extension of TOBi (`SourceTypes`) or of the further
  source types of the settings, which the migration writes for source types unknown to TOBi, e.g.
  `TBL`. It skips hidden files and directories (`.github/release.cmd` would be a command). The
  preview counts the other files by extension (`ExportPlan.getOtherFileTypes()`).
* `SourceTypeProposals` proposes further source types from the file names only: IBM source types
  unknown to TOBi, the `extensions` of the actions in `.vscode/actions.json` of Code for IBM i (read
  by `ExportAnalyzer`, parsed leniently because of comments) and extensions in source directories
  (`.ibmi.json`, which `makei cvtsrcpf` and the migration write, or files of TOBi source types).
  A list of document, script, settings and binary extensions is never proposed. Proposals are only
  hints: the preview names the unselected ones, `SourceTypesDialog` checks only the further source
  types of the settings and *Select Proposed* the proposals. The dialog changes the settings and
  the wizard computes the plan again (`ExportToLibraryWizard.changeFurtherSourceTypes()`), without
  asking again for a missing library. `NLS.bind` drops single apostrophes, so bound messages double
  them.
* Library: `OBJECT_STATISTICS(lib, '*FILE')` joined with `SYSTABLES` (`FILE_TYPE` `S`) and
  `SYSCOLUMNS` (length and CCSID of `SRCDTA`) over the JDBC driver of IBM Toolbox for Java, the
  members from `SYSPARTITIONSTAT`. Program-described files, e.g. `EVFEVENT`, are not in
  `SYSTABLES`.
* Commands (`ExportCommands`) in a remote command server job of its own: `CRTLIB` and `CRTSRCPF`,
  if needed. Per member, the content is written to the temporary stream file
  `<home>/.ifsprojects/tmp/ifsprojects_<id>.export` with CCSID 1208 and copied with
  `CPYFRMSTMF MBROPT(*REPLACE)`. `CPYFRMSTMF` creates a missing member without source type and
  text and keeps both of an existing member. Therefore a new member is added before with `ADDPFM`
  (and removed with `RMVM`, if the copy fails), a replaced member gets its source type and text
  with `CHGPFM` afterwards.
* Lines: `CPYFRMSTMF` counts characters, not bytes, expands tabs to tab stops of 8 and drops a
  byte order mark. `TABEXPN(*YES)` is specified, because no tab may get into a member, even if
  the default of the command has been changed. Lines longer than the record are truncated with the message CPIA083, which is
  also sent, if only trailing blanks are lost. Characters that do not exist in the CCSID of the
  source file become X'3F' without any message. Therefore `SourceCheck` checks the lengths and the
  characters (round trip with `CharConverter`) before the export, instead of evaluating CPIA083.
* CCSID of new source files: only single-byte EBCDIC CCSIDs (space X'40', U+3042 converts to one
  byte). `CRTSRCPF` rejects ASCII and Unicode CCSIDs except 1208, and lines with double-byte
  characters or in UTF-8 are longer than their number of characters.
* Includes (`IncludeResolver`, verified with `CRTBNDRPG` and `CRTBNDCL`):
  * RPG searches a relative name in the current directory (the project directory for TOBi), the
    `INCDIR` directories and the directory of the including file. In each directory it tries the
    name as it is, with `.rpgleinc` and with `.rpgle`. A simple name, that is not found in the IFS,
    is the member `QRPGLESRC,NAME` of the library list. Each copy book needs its own `**FREE`.
  * CL searches the directory of the including file and the `INCDIR` directories, not the current
    directory.
  * `EXEC SQL INCLUDE` names only a member, which the SQL precompiler searches in the source file
    of `INCFILE`, by default the source file of the compiled member. A statement, whose member is
    exported into another source file, is converted and reported as `INCLUDE_FILE`, because the
    export cannot write the source file into the source. `IncludeResolver.resolveSqlInclude`
    searches the directories of RPG without the extensions; that this is a superset of the
    directories of the precompiler does not matter, because the converted statement names the
    member, not the path.
* `RpgLineConverter` (used by `RpgIncludeConverter`): fixed format from column 7, the columns 81
  and later keep their position, compile-time data after the first `**` line are not changed.
  `ClIncludeConverter`: only `INCLUDE SRCSTMF()` on one line. The target is written in the case
  of the keyword, e.g. `/copy inc,consts`.
* `MemberText.insert` writes the block like `import_member_text()` of TOBi 3.4 (verified): lines of
  72 characters from column 7, no blank after the comment start (`      *%METADATA ... *`), after
  line 1 of a `**FREE` source with `//`. Unlike TOBi, panel groups (`PNLGRP`) get it, too.
  `makei cvtsrcpf` itself fails for libraries with `#` in the name (unquoted shell command).
  `MemberText.remove` reverses it: the export does not write the block into the member, if its
  text becomes the member text, so that a round trip does not add it again.
* A file, whose lines are too long for an existing source file, is not exported. The plan
  converts the includes again, until no further file fails, so that no include refers to a missing
  member.
* Settings: IFS projects in the property set `de.tools400.ifsprojects.export` of the filter, local
  IFS projects in the persistent property `export.<connection>` (format of the environment
  variables). Defaults: the preferences `exportCcsid` and `exportRecordLength` and the library
  `objlib` or `curlib` of `iproj.json`.
* Context menus: IBM, iSphere and Eclipse put their actions into the group `additions` too.
  Therefore the commands of the plug-in are placed at the end of the group behind a separator:
  `before=group.team` in the views of RSE (Remote Systems, Remote System Details, Remote Monitor),
  which share the menu ID `org.eclipse.rse.views.common`, and `before=group.properties` in the
  other views. JFace merges the separator with the one of the next group, if none of the commands
  is visible.
* Local IFS projects in the views of RSE: a directory, directory filter or file of *Local Files*
  is an `IRemoteFile` or `ISystemFilterReference`, not an `IResource`. `RseSelections.getLocalResource()`
  maps it to the resource of the innermost open project, whose location contains it (names compared
  like `File.equals()`). `LocalFilePropertyTester` (namespace `localfile`) tests the properties of
  `LocalProjectPropertyTester` for that resource, and `LocalProjectCommands.getSelectedResource()`
  falls back to the same mapping, so that the handlers are shared with the *Project Explorer*. No
  adapter factory `IRemoteFile` -> `IResource`: the commands of other plug-ins, e.g. *Team* and
  *Compare With*, would then appear in the views of RSE too.

## Migration to an IFS project

*Migrate to IFS Project...* on a library or on source files copies the members into a new IFS
project, the reverse of the export. The facts below were verified on the IBM i (7.5, TOBi 3.4).

* The handler reads the source files with `SourceFileCatalog` (`SYSTABLES` `FILE_TYPE` `S` joined
  with `SYSCOLUMNS` of `SRCDTA`, member count from `SYSPARTITIONSTAT`) and the home directory for
  the proposed project directory. Leaving the first page reads the members (`SYSPARTITIONSTAT`:
  name, source type, text) and their contents with `RemoteSession.readMember()` and computes the
  `MigrationPlan` in memory. *Finish* creates the project with `IfsProjectCreator` and starts the
  `MigrationJob`, which writes the files of `MigrationFiles` with `RemoteJobs.writeText()` (CCSID
  1208) and asks before replacing a file. An existing `.gitignore` is not replaced: the job adds the
  missing entries (`GitIgnoreEntries.merge()`) and counts it as replaced, or as skipped, if
  nothing is missing.
* XML: a member, that starts with an XML declaration with an encoding, is written in that encoding
  with its CCSID (`MigrationPlan.Item.getCcsid()`, `MigrationFiles.getCcsids()`), e.g. the packages
  of XMLGEN, which are EBCDIC members with `encoding="ISO-8859-1"`, as ISO-8859-1 with CCSID 819.
  In UTF-8 the file would contradict its declaration. If the encoding is not supported or misses a
  character, the file stays UTF-8 and the plan reports `ENCODING_NOT_KEPT`.
* Why not `makei cvtsrcpf`: it fails for libraries with `#` in the name, renames existing files to
  `name_1.type` instead of asking, ignores errors and converts no includes. The migration writes the
  same format: `qxxxsrc/name.type` in lowercase, the `%METADATA` block and `.ibmi.json` with
  `tgtCcsid` as string. Unlike `makei cvtsrcpf`, `.ibmi.json` contains `version`, which the schema
  of TOBi requires (`docs/prepare-the-project/ibmi-json.md`).
* Member text: source types without comments (`TXT`, `FILE`, `XML`, ...; the comment styles of
  TOBi, `MemberText.hasCommentStyle()`) cannot keep it; the plan reports `TEXT_NOT_KEPT`.
* `CPYTOSTMF` of a member of a source file with CCSID 65535 fails with CPDA08C; with
  `DBFCCSID(1141)` the characters are converted correctly. The CCSID is an option of the first page.
* Copy books: the plan converts the includes once with provisional paths to find the members, that
  are included (`MemberIncludeConverter.getIncludedMembers()`), and maps them to `typeinc`. If more
  than half of the members of a source type in a source file are included, the other members of
  that type become copy books, too, unless their header creates an object, e.g. copy books, that
  are no longer used or only by other libraries.
* RPG: `/copy 'qcpysrc/consts.rpgleinc'` relative to the current directory works in free and fixed
  format (directive from column 7) and nested. `CRTBNDRPG` of a UTF-8 source needs
  `TGTCCSID(*JOB)`; otherwise it reports `RNS9339 Unable to open file`. The conditional block with
  `/if defined(MBR_BUILD)` compiles without `DEFINE`.
* `EXEC SQL INCLUDE` of a member becomes `exec sql include '<path>'`; `CRTSQLRPGI` accepts the path
  with `CVTCCSID(*JOB)`. Because the statement names only a member, whose source file is the
  parameter `INCFILE` of the compiler (default: the source file of the member) and because
  `INCFILE` names one source file, all statements of a member refer to the same source file.
  `MigrationPlan.getSqlIncludeFiles()` determines it: `INCFILE` of the header of the build tool of
  the member (`sources.headers`), otherwise the source file, that contains the members of all
  statements of the member (its own source file first, then the only other migrated source file,
  that contains them all); if no or several contain them, the statements are reported as
  `AMBIGUOUS`. The members found this way become copy books like those of `/COPY`, so they get the
  extension `typeinc` and the `Rules.mk` draft lists them as prerequisites.
* Verified with `CRTSQLRPGI` and `makei build` (7.5, TOBi 3.4):
  * A relative path of `exec sql include '<path>'` is found in the current directory, which is the
    project directory of a TOBi build, and in the directory of the including stream file; absolute
    paths work. The migration therefore writes the path relative to the project directory, like
    `/COPY` (`RpgMemberIncludeConverter.getSqlIncludePath()`, the only place that forms the path).
  * The precompiler searches neither `INCDIR` nor other extensions: both end with
    `SQL8021 Source stream file could not be opened`.
  * It evaluates `/if defined(MBR_BUILD)`, so `IncludeStyle.CONDITIONAL` may enclose an
    `exec sql` statement.
  * An included source, that is free format, needs its own `**FREE` line, like a copy book of
    `/COPY`; otherwise its declarations are read as fixed format and the host variables are
    unknown (`SQL0312`). The migration does not change the content, so a member, that was included
    as a member, already has the right form.
  * An included source must not contain an `EXEC SQL INCLUDE` itself:
    `SQL0008 Nested INCLUDE statements not supported`, for stream files and for members. The
    conversion does not report it: the message applies to members as well, so a source, that
    compiles as a member, has no nested statement, and the migration does not add one.
  * `DBGVIEW(*SOURCE)`, the default of TOBi, fails as soon as a statement includes a stream file:
    `SQL8009 Debug view creation failed` (CPF956B, CPF9551, CPF956A). Without such a statement it
    works, `DBGVIEW(*LIST)` and `(*STMT)` always do. The draft of `Rules.mk` therefore sets
    `private DBGVIEW := *LIST` for an `SQLRPGLE` target, whose converted source includes a stream
    file (verified: the generated rule builds).
  * Members (export): `EXEC SQL INCLUDE HOSTVARS` compiles without `INCFILE`, if `HOSTVARS` is in
    the source file of the compiled member; otherwise it reports
    `SQL0004 Member HOSTVARS for SQL INCLUDE not found` and needs `INCFILE`, which is the reason
    for `Problem.INCLUDE_FILE`.
* CL: `INCLUDE SRCSTMF()` finds a relative path in the directory of the including file (also
  `../dir/file`), not in the current directory. `INCLUDE SRCMBR()` without `SRCFILE` uses the source
  file of the including member.
* TOBi compiles CL from a copy in `QTEMP/QSOURCE` (`crtfrmstmf`) with `INCDIR(*NONE)`, so that a
  relative `INCLUDE SRCSTMF()` fails with CPF9D8D. The draft of `Rules.mk` sets
  `private INCDIR := '<directory>'` for CL targets.
* TOBi passes prerequisites with unknown extensions, e.g. `rpgleinc` and `clleinc`, unchanged to
  make, which runs in the project directory. Without the directory (`consts.rpgleinc` instead of
  `qcpysrc/consts.rpgleinc`), make reports "No rule to make target", the target is not built and
  `makei` still reports success. The draft therefore lists copy books with their path.
* Service programs: `UTILS.SRVPGM: utils.bnd UTILS.MODULE` builds the module of another directory
  first (verified with makei 3.5). The draft makes an RPG or CL member with the name of a binding
  source the module of its service program.
* `$` and `#` in names (TOBi 3.4 and later, `\#` in `Rules.mk`, verified with makei 3.5): a target
  and its source work, also with a recipe. But TOBi replaces them in further prerequisites by
  `DOLLARESCAPE_` and `HASHESCAPE_`, so that a copy book with `$` or `#` is not found ("No rule to
  make target"); without `\`, make reads the rest of the line as a comment.
  If a target with `$` or `#` has no recipe, TOBi does not build any target with a recipe, e.g.
  CL programs and panel groups. In both cases `makei` reports success. The draft therefore writes
  the rules of such members as comments and names the copy books with `$` or `#` in a comment
  instead of listing them as prerequisites. A panel group still needs its recipe in TOBi 3.5, a CL
  program does not.
* `CRTPNLGRP` accepts the `.*` comment block before `:PNLGRP.`.
* The wizard reuses `NewIfsProjectWizardPage`, which shows the error of a proposed directory at
  once and rejects directories with `$` or `#`.
