# Local Windows Executable Inspection

The PC compatibility route must identify the game's real executable architecture and imported Windows DLLs before selecting a runtime. The repository now includes a small, read-only PE header inspector for that first step.

## Run it

On a Linux development environment with Python 3:

```bash
python3 tools/inspect_pe.py /path/to/your/local/game.exe
```

The tool prints JSON containing:
- PE machine type (for example, x86 or x86-64);
- PE optional-header bitness;
- Windows subsystem;
- whether the input is a DLL;
- imported DLL names from the PE import directory.

It does not execute, patch, unpack, or upload the executable. Run it against a copy you are authorised to inspect. Do not commit or upload the game executable, game assets, or generated proprietary data to this repository or CI.

## Important limits

This is an initial static-header check, not a full reverse-engineering report. It does not resolve delay-loaded imports, dynamically loaded libraries, API-set forwarding, registry dependencies, DirectX feature use, PhysX requirements, Bink usage, DRM, or runtime behaviour. An imported DLL name also does not prove that a specific redistributable must be installed.

The result helps answer the first question: whether the executable is a 32-bit x86 or 64-bit Windows program. That matters because an ARM64 Android runtime must provide a compatible guest execution path; an ARM64 host alone does not make 32-bit x86 software run.

## Next validation

1. Run the inspector locally on the main game executable and any relevant launcher executable.
2. Share only the JSON output, not the executable itself.
3. Compare imported DLLs with trustworthy documentation and the actual runtime error messages.
4. Test a small original Windows program in the proposed compatibility environment before trying the game.
