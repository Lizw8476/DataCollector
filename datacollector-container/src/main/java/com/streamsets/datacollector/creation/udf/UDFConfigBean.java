package com.streamsets.datacollector.creation.udf;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class UDFConfigBean {
   @ConfigDef(
      required = true,
      type = Type.RUNTIME,
      label = "UDF Definition Mode",
      displayPosition = 10,
      group = "ADVANCED",
      defaultValue = "INLINE"
   )
   public JavaUDFUploadType uploadType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "UDF Name",
      description = "Name to use in the pipeline to call the UDF",
      displayPosition = 20,
      group = "ADVANCED"
   )
   public String sqlName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Java Handler Function",
      description = "Static handler function to use in the UDF",
      displayPosition = 30,
      group = "ADVANCED"
   )
   public String javaFunctionName;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Temporary Function",
      description = "Temporary function to use in the UDF",
      displayPosition = 30,
      group = "ADVANCED"
   )
   public boolean isTemporaryFunction;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Target Path for Jar",
      defaultValue = "@~/",
      description = "Path to the internal Snowflake stage to store the compiled UDF. Do not include the jar name in the path.",
      displayPosition = 30,
      group = "ADVANCED"
   )
   public String jarTargetPath;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.JAVA,
      label = "Java UDF Class Definition",
      description = "Define a Java class with a static handler function and any other functions and state required. Include all necessary import statements.",
      displayPosition = 30,
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "uploadType",
   triggeredByValues = {"INLINE"}
)}
   )
   public String javaUDF;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Local Path to JAR File",
      displayPosition = 30,
      group = "ADVANCED",
      defaultValue = "@~/",
      dependencies = {@Dependency(
   configName = "uploadType",
   triggeredByValues = {"JAR"}
)}
   )
   public String jarPath;

   public UDFConfigBean() {
      this.uploadType = JavaUDFUploadType.INLINE;
   }
}
