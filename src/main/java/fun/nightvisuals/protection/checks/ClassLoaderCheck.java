package fun.nightvisuals.protection.checks;

import fun.nightvisuals.protection.utils.DefenseMatrix;

public class ClassLoaderCheck {
    private static final String[] ALLOWED_LOADERS = { "fabricmc", "Knot", "AppClassLoader", "Launcher" };

    public static void check() {
        String loader = ClassLoaderCheck.class.getClassLoader().getClass().getName();
        for (String allowedLoader : ALLOWED_LOADERS) {
            if (loader.contains(allowedLoader)) return;
        }
        DefenseMatrix.triggerFault("Netty: Pipeline exception");
    }
}