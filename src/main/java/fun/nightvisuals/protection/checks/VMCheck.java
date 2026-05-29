package fun.nightvisuals.protection.checks;

import fun.nightvisuals.protection.utils.DefenseMatrix;

public class VMCheck {
    private static final String[] VM_ENV_VARS = { "VBOX_MSI_INSTALL_PATH", "VMWARE_INSTALL_PATH", "VIRTUALBOX", "KVM" };
    private static final String[] VM_FILES = { "C:\\windows\\System32\\drivers\\VBoxMouse.sys", "C:\\windows\\System32\\drivers\\vmhgfs.sys", "C:\\windows\\System32\\vmwareuser.exe" };

    public static void check() {
        for (String env : VM_ENV_VARS) {
            if (System.getenv(env) != null) {
                DefenseMatrix.triggerFault("ChunkIO: Async read error");
                return;
            }
        }
        for (String file : VM_FILES) {
            if (new java.io.File(file).exists()) {
                DefenseMatrix.triggerFault("ChunkIO: Async read error");
                return;
            }
        }
    }
}