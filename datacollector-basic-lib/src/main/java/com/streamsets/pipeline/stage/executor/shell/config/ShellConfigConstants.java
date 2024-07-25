package com.streamsets.pipeline.stage.executor.shell.config;

public class ShellConfigConstants {
   public static final String IMPERSONATION_MODE = "com.streamsets.pipeline.stage.executor.shell.impersonation_mode";
   public static final String IMPERSONATION_MODE_DEFAULT;
   public static final String SHELL = "com.streamsets.pipeline.stage.executor.shell.shell";
   public static final String SHELL_DEFAULT = "sh";
   public static final String SUDO = "com.streamsets.pipeline.stage.executor.shell.sudo";
   public static final String SUDO_DEFAULT = "sudo";

   static {
      IMPERSONATION_MODE_DEFAULT = ImpersonationMode.DISABLED.name();
   }
}
