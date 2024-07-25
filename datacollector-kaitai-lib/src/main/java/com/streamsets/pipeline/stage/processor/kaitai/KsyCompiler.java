package com.streamsets.pipeline.stage.processor.kaitai;

import com.streamsets.pipeline.stage.processor.kaitai.exception.KaitaiCompilerException;
import io.kaitai.struct.CppRuntimeConfig;
import io.kaitai.struct.JavaMain;
import io.kaitai.struct.JavaRuntimeConfig;
import io.kaitai.struct.Main;
import io.kaitai.struct.RuntimeConfig;
import io.kaitai.struct.JavaMain.CLIConfig.;
import io.kaitai.struct.format.ClassSpec;
import io.kaitai.struct.format.ClassSpecs;
import io.kaitai.struct.formats.JavaClassSpecs;
import io.kaitai.struct.formats.JavaKSYParser;
import io.kaitai.struct.precompile.YAMLParserError;
import java.io.BufferedReader;
import java.io.File;
import java.io.StringReader;
import java.io.Writer;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.apache.commons.lang.RandomStringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import scala.Some;
import scala.collection.Iterator;
import scala.collection.JavaConverters;
import scala.collection.Seq;
import scala.concurrent.Await;
import scala.concurrent.duration.Duration;

public class KsyCompiler {
   public static final String JAVA_FILE_EXT = ".java";
   private String kaitaiBinaryPackage = "kaitaistruct.com.streamsets.formats.binary." + RandomStringUtils.randomAlphabetic(10).toLowerCase();
   private final Logger LOG = LoggerFactory.getLogger(KsyCompiler.class);
   private String ksyFilePath;
   private JavaMain compiler;
   private ClassSpecs specs;
   private JavaMain.CLIConfig config;

   public KsyCompiler(String ksyFilePath) {
      this.ksyFilePath = ksyFilePath;
   }

   public static String toCamelCase(String s) {
      if ((s.contains("_") || s.toLowerCase().equals(s)) && s.length() != 0) {
         return s.contains("$") ? (String)Arrays.stream(s.split("\\$")).map(KsyCompiler::toCamelCase).collect(Collectors.joining("$")) : (String)Arrays.stream(s.split("_")).map(KsyCompiler::toProperCase).collect(Collectors.joining());
      } else {
         return s;
      }
   }

   private static String toProperCase(String s) {
      return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
   }

   private static JavaMain.CLIConfig getCLIConfig(String filePath, File outputDir, boolean autoRead, String targetPackage) {
      Seq srcFiles = toSeq((Object)(new File(filePath)));
      Seq targetLangs = toSeq((Object)"java");
      return new JavaMain.CLIConfig((Seq)getScalaDefaultValue(.MODULE$, 1, Seq.class), srcFiles, outputDir, targetLangs, false, false, (Seq)getScalaDefaultValue(.MODULE$, 7, Seq.class), getRuntimeConfig(autoRead, targetPackage));
   }

   private static RuntimeConfig getRuntimeConfig(boolean autoRead, String javaPackage) {
      JavaRuntimeConfig javaRuntimeConfig = new JavaRuntimeConfig(javaPackage, (String)getScalaDefaultValue(io.kaitai.struct.JavaRuntimeConfig..MODULE$, 2, String.class), (String)getScalaDefaultValue(io.kaitai.struct.JavaRuntimeConfig..MODULE$, 3, String.class));
      return new RuntimeConfig(autoRead, (Boolean)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 2, Boolean.class), (Boolean)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 3, Boolean.class), (CppRuntimeConfig)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 4, CppRuntimeConfig.class), (String)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 5, String.class), javaRuntimeConfig, (String)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 7, String.class), (String)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 8, String.class), (String)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 9, String.class), (String)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 10, String.class), (String)getScalaDefaultValue(io.kaitai.struct.RuntimeConfig..MODULE$, 11, String.class));
   }

   private static Object getScalaDefaultValue(Object baseConfig, int item, Class retClass) {
      Method[] getDefaultValue = (Method[])Arrays.stream(baseConfig.getClass().getDeclaredMethods()).filter((m) -> {
         return m.getName().equals("apply$default$" + item);
      }).toArray((x$0) -> {
         return new Method[x$0];
      });
      if (getDefaultValue.length == 1) {
         try {
            return retClass.cast(getDefaultValue[0].invoke(baseConfig));
         } catch (InvocationTargetException | IllegalAccessException var5) {
            throw new IllegalArgumentException("Scala object has no default value for parameter " + item);
         }
      } else {
         throw new IllegalArgumentException("Scala object has no default value for parameter " + item);
      }
   }

   private static Seq toSeq(Object item) {
      ArrayList al = new ArrayList();
      al.add(item);
      return toSeq((List)al);
   }

   private static Seq toSeq(List inputList) {
      return ((Iterator)JavaConverters.asScalaIteratorConverter(inputList.iterator()).asScala()).toSeq();
   }

   public String compile() throws KaitaiCompilerException {
      if (this.compiler == null) {
         if (this.config == null) {
            this.config = getCLIConfig(this.ksyFilePath, Utils.SYSTEM_TEMP_FOLDER, false, this.kaitaiBinaryPackage);
         }

         this.compiler = new JavaMain(this.config);
      }

      String parserName = null;

      try {
         this.specs = this.templateToSpecs();
         this.complieInJava(this.compiler, this.specs, Utils.SYSTEM_TEMP_FOLDER.getAbsolutePath());
         JavaCompiler javaCompiler = ToolProvider.getSystemJavaCompiler();
         parserName = toCamelCase((String)this.specs.firstSpec().name().head());
         String filePath = Utils.SYSTEM_TEMP_FOLDER.getAbsolutePath() + Utils.PATH_SEPARATOR + Utils.packageToPath(this.kaitaiBinaryPackage) + Utils.PATH_SEPARATOR + parserName + ".java";
         File src = new File(filePath);
         String classpath = System.getProperty("java.class.path") + File.pathSeparator + Utils.KAITAI_STRUCT_JAR_PATH;
         List optionList = new ArrayList();
         optionList.addAll(Arrays.asList("-classpath", classpath));
         DiagnosticCollector diagnostics = new DiagnosticCollector();

         try {
            StandardJavaFileManager fileManager = javaCompiler.getStandardFileManager(diagnostics, null, null);

            try {
               Iterable fileObjects = fileManager.getJavaFileObjects(new File[]{src});
               JavaCompiler.CompilationTask task = javaCompiler.getTask(null, fileManager, diagnostics, optionList, null, fileObjects);
               Boolean result = task.call();
               if (result == null || !result) {
                  throw new KaitaiCompilerException(Errors.KAITAI_02, new Object[]{parserName + ".java"});
               }
            } catch (Throwable var13) {
               if (fileManager != null) {
                  try {
                     fileManager.close();
                  } catch (Throwable var12) {
                     var13.addSuppressed(var12);
                  }
               }

               throw var13;
            }

            if (fileManager != null) {
               fileManager.close();
            }
         } catch (Exception var14) {
            throw new KaitaiCompilerException(Errors.KAITAI_02, var14, new Object[]{parserName});
         }
      } catch (Exception var15) {
         throw new KaitaiCompilerException(Errors.KAITAI_03, var15, new Object[]{this.ksyFilePath, var15.getMessage()});
      }

      return this.kaitaiBinaryPackage + "." + parserName;
   }

   private void complieInJava(JavaMain ksyCompiler, ClassSpecs specs, String absolutePath) {
      ksyCompiler.compileOneLang(specs, "java", absolutePath);
   }

   private ClassSpecs templateToSpecs() throws KaitaiCompilerException {
      this.config = getCLIConfig(this.ksyFilePath, Utils.SYSTEM_TEMP_FOLDER, false, this.kaitaiBinaryPackage);
      ClassSpecs specs;
      if (Paths.get(this.ksyFilePath).toFile().exists()) {
         specs = JavaKSYParser.localFileToSpecs(this.ksyFilePath, this.config);
      } else {
         specs = this.templateBufferToSpecs();
      }

      return specs;
   }

   private ClassSpecs templateBufferToSpecs() throws KaitaiCompilerException {
      StringReader sr = new StringReader(this.ksyFilePath);
      BufferedReader br = new BufferedReader(sr);

      ClassSpec firstSpec;
      try {
         Object scalaSrc = JavaKSYParser.readerToYaml(br);
         firstSpec = ClassSpec.fromYaml(scalaSrc);
      } catch (MarkedYAMLException var7) {
         Mark mark = var7.getProblemMark();
         throw new YAMLParserError(var7.getProblem(), new Some(""), new Some(mark.getLine() + 1), new Some(mark.getColumn() + 1));
      }

      JavaClassSpecs specs = new JavaClassSpecs(".", this.config.importPaths(), firstSpec);

      try {
         Await.result(Main.importAndPrecompile(specs, this.config.runtime()), Duration.Inf());
         return specs;
      } catch (Exception var6) {
         throw new KaitaiCompilerException(Errors.KAITAI_12, var6, new Object[]{var6.getMessage()});
      }
   }
}
