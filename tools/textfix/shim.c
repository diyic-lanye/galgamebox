/* Sakura CN shim: reroute kernelbase's ntdll IAT slots to the CN patch's fresh trampoline stubs.
   Rationale: the CN patch installs E9 hooks at ntdll exports; under Box64 dynarec these addresses
   were already translated before the hooks were installed, so calls bypassing the IAT never reach
   the patch. Kernelbase's call sites go through its IAT, so rewriting the IAT to point at the
   patch's trampoline (page+0x0f) makes the hooks effective without touching ntdll code. */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <stdio.h>
#include <string.h>
#include <stdint.h>

#define NH 21

static const char *g_names[NH] = {
    "LdrFindResource_U", "LdrAccessResource", "LoadStringA", "LoadStringW", "NtQueryAttributesFile",
    "NtCreateFile", "NtOpenFile", "NtReadFile", "NtQueryInformationFile", "NtQueryVolumeInformationFile",
    "NtSetInformationFile", "NtQueryDirectoryFile", "NtCreateSection", "NtQuerySection", "NtMapViewOfSection",
    "NtUnmapViewOfSection", "NtQueryVirtualMemory", "NtProtectVirtualMemory", "DbgUiRemoteBreakin", "NtClose",
    "NtQueryObject" };

static HINSTANCE g_hinst;

static void shim_log(const char *line)
{
    char path[MAX_PATH];
    FILE *f;
    GetModuleFileNameA(g_hinst, path, MAX_PATH);
    { char *p = strrchr(path, '\\'); if (p) strcpy(p + 1, "shim_out.txt"); }
    f = fopen(path, "a");
    if (!f) return;
    fprintf(f, "%s\n", line);
    fclose(f);
}

static uint32_t find_trampoline(HMODULE nt, const char *name)
{
    void *p = NULL;
    unsigned char *e;
    int32_t d;
    unsigned char *pg;
    if (nt) p = (void*)GetProcAddress(nt, name);
    if (!p) p = (void*)GetProcAddress(GetModuleHandleA("kernelbase.dll"), name);
    if (!p) return 0;
    e = (unsigned char*)p;
    if (e[0] != 0xE9) return 0;
    d = *(int32_t*)(e + 1);
    pg = e + 5 + d - 0x0F;
    if (pg[0x0F] != 0xFF || pg[0x10] != 0x25 || pg[0x11] != 0x15) return 0;
    return (uint32_t)(uintptr_t)(pg + 0x0F); /* jmp [pg+0x15] -> patch handler */
}

static DWORD WINAPI shim_thread(LPVOID p)
{
    int reported = -1;
    (void)p;
    for (;;) {
        HMODULE nt = GetModuleHandleA("ntdll.dll");
        HMODULE kb = GetModuleHandleA("kernelbase.dll");
        unsigned char *img = (unsigned char*)kb;
        int changed = 0;
        int total = 0;
        if (nt && kb) {
            uint32_t e_lfanew = *(uint32_t*)(img + 0x3C);
            unsigned char *ntp = img + e_lfanew;
            uint16_t magic = *(uint16_t*)(ntp + 0x18);
            uint32_t imp_rva = 0;
            if (magic == 0x10b) imp_rva = *(uint32_t*)(ntp + 0x18 + 0x68);
            if (imp_rva) {
                unsigned char *d = img + imp_rva;
                int i, j, k;
                uint32_t targets[NH];
                for (k = 0; k < NH; k++) targets[k] = find_trampoline(nt, g_names[k]);
                for (i = 0; i < 128; i++, d += 20) {
                    uint32_t oft = *(uint32_t*)(d + 0);
                    uint32_t ft = *(uint32_t*)(d + 16);
                    uint32_t nm = *(uint32_t*)(d + 12);
                    char *dll;
                    if (!nm) break;
                    dll = (char*)(img + nm);
                    if (_stricmp(dll, "ntdll.dll") != 0) continue;
                    for (j = 0; ; j++) {
                        uint32_t v = *(uint32_t*)(img + oft + j * 4);
                        char *nm2;
                        if (!v) break;
                        if (v & 0x80000000) continue;
                        nm2 = (char*)(img + v + 2);
                        for (k = 0; k < NH; k++) {
                            if (!targets[k] || strcmp(nm2, g_names[k]) != 0) continue;
                            {
                                uint32_t *slot = (uint32_t*)(img + ft + j * 4);
                                if (*slot != targets[k]) {
                                    DWORD old;
                                    if (VirtualProtect(slot, 4, PAGE_READWRITE, &old)) {
                                        *slot = targets[k];
                                        VirtualProtect(slot, 4, old, &old);
                                        changed = 1;
                                    } else {
                                        *slot = targets[k];
                                        changed = 1;
                                    }
                                }
                                total++;
                            }
                        }
                    }
                }
            }
        }
        if (changed || total != reported) {
            char l[128];
            snprintf(l, sizeof(l), "SHIM changed=%d total=%d", changed, total);
            shim_log(l);
            reported = total;
        }
        if (total >= 16) break;
        Sleep(200);
    }
    return 0;
}

BOOL WINAPI DllMain(HINSTANCE hinst, DWORD reason, LPVOID reserved)
{
    if (reason == DLL_PROCESS_ATTACH) {
        g_hinst = hinst;
        DisableThreadLibraryCalls(hinst);
        CreateThread(NULL, 0, shim_thread, NULL, 0, NULL);
    }
    return TRUE;
}
