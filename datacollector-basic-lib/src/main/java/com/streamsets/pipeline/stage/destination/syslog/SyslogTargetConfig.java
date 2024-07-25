package com.streamsets.pipeline.stage.destination.syslog;

import com.cloudbees.syslog.MessageFormat;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;

public class SyslogTargetConfig {
   @ConfigDef(
      required = true,
      label = "Protocol",
      type = Type.MODEL,
      defaultValue = "UDP",
      description = "Syslog protocol",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG"
   )
   @ValueChooserModel(ProtocolChooserValues.class)
   public String protocol;
   @ConfigDef(
      required = true,
      label = "Syslog Host",
      type = Type.STRING,
      defaultValue = "localhost",
      description = "Syslog server hostname",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG"
   )
   public String serverName;
   @ConfigDef(
      required = true,
      label = "Syslog Port",
      type = Type.NUMBER,
      defaultValue = "514",
      description = "Syslog port",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG"
   )
   public int serverPort;
   @ConfigDef(
      required = true,
      label = "Message Format",
      type = Type.MODEL,
      defaultValue = "RFC_5424",
      description = "Message format to use for messages sent over UDP. TCP messages will use RFC 6587 regardless of this setting.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependsOn = "protocol",
      triggeredByValue = {"UDP"}
   )
   @ValueChooserModel(MessageFormatChooserValues.class)
   public MessageFormat messageFormat;
   @ConfigDef(
      required = false,
      label = "Socket Connection Timeout (ms)",
      type = Type.NUMBER,
      defaultValue = "500",
      description = "TCP socket connection timeout in milliseconds",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "SYSLOG",
      dependsOn = "protocol",
      triggeredByValue = {"TCP"}
   )
   public int timeout;
   @ConfigDef(
      required = false,
      label = "TCP Connection Retries",
      type = Type.NUMBER,
      defaultValue = "2",
      description = "Number of times to retry a TCP connection",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "SYSLOG",
      dependsOn = "protocol",
      triggeredByValue = {"TCP"}
   )
   public int retries;
   @ConfigDef(
      required = true,
      label = "Enable SSL",
      type = Type.BOOLEAN,
      defaultValue = "false",
      description = "Enable SSL for TCP connections",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependsOn = "protocol",
      triggeredByValue = {"TCP"}
   )
   public boolean useSsl;
   @ConfigDef(
      required = true,
      label = "TrustStore Path",
      type = Type.STRING,
      description = "Path to TrustStore",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependsOn = "useSsl",
      triggeredByValue = {"true"}
   )
   public String trustStorePath;
   @ConfigDef(
      required = true,
      label = "TrustStore Password",
      type = Type.CREDENTIAL,
      description = "Password for TrustStore",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependsOn = "useSsl",
      triggeredByValue = {"true"}
   )
   public CredentialValue trustStorePassword;
   @ConfigDef(
      required = true,
      label = "Enable TLS",
      type = Type.BOOLEAN,
      defaultValue = "false",
      description = "Enable TLS for TCP connections",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependencies = {@Dependency(
   configName = "protocol",
   triggeredByValues = {"TCP"}
), @Dependency(
   configName = "useSsl",
   triggeredByValues = {"true"}
)}
   )
   public boolean useTls;
   @ConfigDef(
      required = true,
      label = "Enable Mutual TLS",
      type = Type.BOOLEAN,
      defaultValue = "false",
      description = "Enable Mutual TLS for TCP connections",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependencies = {@Dependency(
   configName = "protocol",
   triggeredByValues = {"TCP"}
), @Dependency(
   configName = "useTls",
   triggeredByValues = {"true"}
)}
   )
   public boolean useMtls;
   @ConfigDef(
      required = true,
      label = "KeyStore Path",
      type = Type.STRING,
      description = "Path to KeyStore",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependsOn = "useMtls",
      triggeredByValue = {"true"}
   )
   public String keyStorePath;
   @ConfigDef(
      required = true,
      label = "KeyStore Password",
      type = Type.CREDENTIAL,
      description = "Password for KeyStore",
      displayPosition = 130,
      displayMode = DisplayMode.BASIC,
      group = "SYSLOG",
      dependsOn = "useMtls",
      triggeredByValue = {"true"}
   )
   public CredentialValue keyStorePassword;
   @ConfigDef(
      required = true,
      label = "Timestamp",
      type = Type.STRING,
      defaultValue = "${time:now()}",
      description = "Expression to get the message timestamp. Default is the current system time.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "MESSAGE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String timestampEL;
   @ConfigDef(
      required = true,
      label = "Hostname",
      type = Type.STRING,
      defaultValue = "localhost",
      description = "Expression to get the messsage hostname",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "MESSAGE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String hostnameEL;
   @ConfigDef(
      required = true,
      label = "Severity Level",
      type = Type.STRING,
      defaultValue = "6",
      description = "Expression to get the severity level integer. Default is 6 (Informational).",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "MESSAGE",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String severityEL;
   @ConfigDef(
      required = true,
      label = "Syslog Facility",
      type = Type.STRING,
      defaultValue = "1",
      description = "Expression to get the syslog facility integer. Default is 1 (User).",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "MESSAGE",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String facilityEL;
   @ConfigDef(
      required = false,
      label = "Application Name",
      type = Type.STRING,
      description = "Expression to get the application name",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "MESSAGE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String appNameEL;
   @ConfigDef(
      required = false,
      label = "Message ID",
      type = Type.STRING,
      description = "Expression to get the message ID",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "MESSAGE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String messageIdEL;
   @ConfigDef(
      required = false,
      label = "Process ID",
      type = Type.STRING,
      description = "Expression to get the process ID",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "MESSAGE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String processIdEL;

   public SyslogTargetConfig() {
      this.messageFormat = MessageFormat.RFC_5424;
      this.timeout = 500;
      this.retries = 2;
      this.timestampEL = "${time:now()}";
      this.appNameEL = "";
      this.messageIdEL = "";
      this.processIdEL = "";
   }
}
