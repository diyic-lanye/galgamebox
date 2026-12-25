/* GalgameBox text-fix compatibility launcher.
 *
 * Reads wlcfg.txt (UTF-8) next to itself, starts the target exe suspended, injects the shim
 * DLL via a LoadLibraryW remote thread, resumes the game and waits for it to exit.
 * Built as a GUI-subsystem executable so no console window appears. Error info is written to
 * launcher_out.txt next to the launcher.
 */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <stdio.h>
#include <stdarg.h>

static void logmsg(const wchar_t *fmt, ...)
{
    wchar_t buf[1024];
    wchar_t path[MAX_PATH];
    va_list ap;
    FILE *f;
    va_start(ap, fmt);
    _vsnwprintf(buf, sizeof(buf) / sizeof(buf[0]) - 1, fmt, ap);
    buf[sizeof(buf) / sizeof(buf[0]) - 1] = 0;
    va_end(ap);
    if (GetModuleFileNameW(NULL, path, MAX_PATH)) {
        wchar_t *p = wcsrchr(path, L'\\');
        if (p) wcscpy(p + 1, L"launcher_out.txt");
        f = _wfopen(path, L"a");
        if (f) { fwprintf(f, L"%ls\n", buf); fclose(f); }
    }
}

static int is_absolute(const wchar_t *v)
{
    return (v[0] == L'\\') || (wcslen(v) >= 2 && v[1] == L':');
}

static void resolve_relative(wchar_t *out, size_t n, const wchar_t *selfdir, const wchar_t *value)
{
    wchar_t tmp[1024];
    if (value[0] == 0) { out[0] = 0; return; }
    if (is_absolute(value)) {
        wcsncpy(out, value, n - 1);
        out[n - 1] = 0;
        return;
    }
    if (selfdir[0]) {
        _snwprintf(tmp, sizeof(tmp) / sizeof(tmp[0]) - 1, L"%ls%ls", selfdir, value);
        tmp[sizeof(tmp) / sizeof(tmp[0]) - 1] = 0;
        wcsncpy(out, tmp, n - 1);
    } else {
        wcsncpy(out, value, n - 1);
    }
    out[n - 1] = 0;
}

/* Reads wlcfg.txt as raw bytes and decodes each line as UTF-8 (independent of the CRT locale). */
static void read_cfg(wchar_t *exe, size_t en, wchar_t *cwd, size_t cn, wchar_t *dll, size_t dn, const wchar_t *cfg)
{
    HANDLE h;
    char raw[4096];
    DWORD got = 0;
    int line = 0;
    size_t pos = 0;
    exe[0] = cwd[0] = dll[0] = 0;
    h = CreateFileW(cfg, GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE, NULL, OPEN_EXISTING, FILE_ATTRIBUTE_NORMAL, NULL);
    if (h == INVALID_HANDLE_VALUE) return;
    if (!ReadFile(h, raw, sizeof(raw) - 1, &got, NULL)) got = 0;
    CloseHandle(h);
    raw[got] = 0;
    while (line < 3 && pos <= got) {
        size_t start = pos;
        size_t end;
        wchar_t *out = line == 0 ? exe : (line == 1 ? cwd : dll);
        size_t outn = line == 0 ? en : (line == 1 ? cn : dn);
        while (pos < got && raw[pos] != '\n') pos++;
        end = pos;
        if (end > start && raw[end - 1] == '\r') end--;
        if (end > start) {
            int wn = MultiByteToWideChar(CP_UTF8, 0, raw + start, (int)(end - start), out, (int)outn - 1);
            if (wn <= 0) {
                wn = MultiByteToWideChar(CP_ACP, 0, raw + start, (int)(end - start), out, (int)outn - 1);
            }
            if (wn < 0) wn = 0;
            out[wn] = 0;
        } else {
            out[0] = 0;
        }
        line++;
        pos = (pos < got) ? pos + 1 : got + 1;
    }
}

int WINAPI WinMain(HINSTANCE hi, HINSTANCE hp, LPSTR cmd, int show)
{
    wchar_t self[MAX_PATH];
    wchar_t cfg[MAX_PATH];
    wchar_t exe[512], cwd[512], dll[512];
    wchar_t cmdline[1024];
    wchar_t selfdir[MAX_PATH];
    wchar_t *slash;
    STARTUPINFOW si;
    PROCESS_INFORMATION pi;
    void *remote;
    HANDLE th;
    size_t len;
    (void)hi; (void)hp; (void)cmd; (void)show;
    exe[0] = cwd[0] = dll[0] = 0;
    self[0] = 0;
    GetModuleFileNameW(NULL, self, MAX_PATH);
    wcsncpy(cfg, self, MAX_PATH - 1);
    cfg[MAX_PATH - 1] = 0;
    slash = wcsrchr(cfg, L'\\');
    if (slash) wcscpy(slash + 1, L"wlcfg.txt"); else wcscpy(cfg, L"W:\\wlcfg.txt");
    read_cfg(exe, sizeof(exe) / sizeof(exe[0]), cwd, sizeof(cwd) / sizeof(cwd[0]),
             dll, sizeof(dll) / sizeof(dll[0]), cfg);
    if (exe[0] == 0) wcscpy(exe, L"BGI.chs.exe");
    if (dll[0] == 0) wcscpy(dll, L"shim.dll");

    wcsncpy(selfdir, self, MAX_PATH - 1);
    selfdir[MAX_PATH - 1] = 0;
    {
        wchar_t *q = wcsrchr(selfdir, L'\\');
        if (q) q[1] = 0; else selfdir[0] = 0;
    }
    resolve_relative(exe, sizeof(exe) / sizeof(exe[0]), selfdir, exe);
    if (cwd[0] == 0 || wcscmp(cwd, L".") == 0) {
        wcsncpy(cwd, selfdir, sizeof(cwd) / sizeof(cwd[0]) - 1);
        cwd[sizeof(cwd) / sizeof(cwd[0]) - 1] = 0;
    } else {
        resolve_relative(cwd, sizeof(cwd) / sizeof(cwd[0]), selfdir, cwd);
    }
    resolve_relative(dll, sizeof(dll) / sizeof(dll[0]), selfdir, dll);
    if (dll[0] == 0) wcscpy(dll, L"shim.dll");

    memset(&si, 0, sizeof(si)); si.cb = sizeof(si);
    memset(&pi, 0, sizeof(pi));
    _snwprintf(cmdline, sizeof(cmdline) / sizeof(cmdline[0]) - 1, L"\"%ls\"", exe);
    cmdline[sizeof(cmdline) / sizeof(cmdline[0]) - 1] = 0;
    if (!CreateProcessW(exe, cmdline, NULL, NULL, FALSE, CREATE_SUSPENDED, NULL, cwd, &si, &pi)) {
        logmsg(L"CreateProcess failed %lu exe=%ls cwd=%ls", (unsigned long)GetLastError(), exe, cwd);
        return 1;
    }
    len = (wcslen(dll) + 1) * sizeof(wchar_t);
    remote = VirtualAllocEx(pi.hProcess, NULL, len, MEM_COMMIT | MEM_RESERVE, PAGE_READWRITE);
    if (!remote) { logmsg(L"VirtualAllocEx failed %lu", (unsigned long)GetLastError()); TerminateProcess(pi.hProcess, 1); return 1; }
    if (!WriteProcessMemory(pi.hProcess, remote, dll, len, NULL)) { logmsg(L"WriteProcessMemory failed %lu", (unsigned long)GetLastError()); TerminateProcess(pi.hProcess, 1); return 1; }
    th = CreateRemoteThread(pi.hProcess, NULL, 0, (LPTHREAD_START_ROUTINE)GetProcAddress(GetModuleHandleW(L"kernel32.dll"), "LoadLibraryW"), remote, 0, NULL);
    if (!th) { logmsg(L"CreateRemoteThread failed %lu", (unsigned long)GetLastError()); TerminateProcess(pi.hProcess, 1); return 1; }
    WaitForSingleObject(th, 5000);
    CloseHandle(th);
    VirtualFreeEx(pi.hProcess, remote, 0, MEM_RELEASE);
    ResumeThread(pi.hThread);
    WaitForSingleObject(pi.hProcess, INFINITE);
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return 0;
}
