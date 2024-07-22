package com.streamsets.pipeline.api.impl.annotationsprocessor;

import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.ElDef;
import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.StatsAggregatorStage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.credential.CredentialStoreDef;
import com.streamsets.pipeline.api.delegate.StageLibraryDelegateDef;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.InterceptorDef;
import com.streamsets.pipeline.api.lineage.LineagePublisherDef;
import com.streamsets.pipeline.api.service.ServiceDef;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedOptions;
import javax.annotation.processing.SupportedSourceVersion;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import javax.tools.Diagnostic.Kind;

@SupportedAnnotationTypes({"com.streamsets.pipeline.api.StageDef", "com.streamsets.pipeline.api.GenerateResourceBundle", "com.streamsets.pipeline.api.ElDef", "com.streamsets.pipeline.api.lineage.LineagePublisherDef", "com.streamsets.pipeline.api.credential.CredentialStoreDef", "com.streamsets.pipeline.api.service.ServiceDef", "com.streamsets.pipeline.api.delegate.StageLibraryDelegateDef", "com.streamsets.pipeline.api.interceptor.InterceptorDef", "com.streamsets.pipeline.api.ConnectionDef", "com.streamsets.pipeline.api.ConnectionVerifierDef"})
@SupportedSourceVersion(SourceVersion.RELEASE_8)
@SupportedOptions({"streamsets.datacollector.annotationsprocessor.skip"})
public class PipelineAnnotationsProcessor extends AbstractProcessor {
   static final String SKIP_PROCESSOR = "streamsets.datacollector.annotationsprocessor.skip";
   public static final String STAGES_FILE = "PipelineStages.json";
   public static final String LINEAGE_PUBLISHERS_FILE = "LineagePublishers.json";
   public static final String SERVICES_FILE = "Services.json";
   public static final String ELDEFS_FILE = "ElDefinitions.json";
   public static final String BUNDLES_FILE = "datacollector-resource-bundles.json";
   public static final String CREDENTIAL_STORE_FILE = "CredentialStores.json";
   public static final String INTERCEPTORS_FILE = "Interceptors.json";
   public static final String STAGE_DEF_LIST_FILE = "StageDefList.json";
   public static final String DELEGATE_LIST_FILE = "Delegates.json";
   public static final String CONNECTIONS_LIST_FILE = "Connections.json";
   public static final String CONNECTION_VERIFIERS_LIST_FILE = "ConnectionVerifiers.json";
   public static final String CONNECTION_DEF_LIST_FILE = "ConnectionDefList.json";
   public static final String CREDENTIAL_STORE_DEF_LIST_FILE = "CredentialStoreDefList.json";
   private boolean skipProcessor;
   private ProcessingEnvironment processingEnv;
   private final List stagesClasses = new ArrayList();
   private final List lineagePublishersClasses = new ArrayList();
   private final List servicesClasses = new ArrayList();
   private final List elDefClasses = new ArrayList();
   private final List bundleClasses = new ArrayList();
   private final List credentialStoreClasses = new ArrayList();
   private final List interceptorClasses = new ArrayList();
   private final List delegateCLasses = new ArrayList();
   private final List stageDefJsonList = new ArrayList();
   private final List connectionDefJsonList = new ArrayList();
   private final List credentialStoreDefJsonList = new ArrayList();
   private final List connectionsClasses = new ArrayList();
   private final List connectionVerifiersClasses = new ArrayList();
   private boolean error;
   private TypeMirror typeOfSource;
   private TypeMirror typeOfPushSource;
   private TypeMirror typeOfProcessor;
   private TypeMirror typeOfExecutor;
   private TypeMirror typeOfTarget;

   public synchronized void init(ProcessingEnvironment processingEnv) {
      super.init(processingEnv);
      this.skipProcessor = processingEnv.getOptions().containsKey("streamsets.datacollector.annotationsprocessor.skip");
      this.processingEnv = processingEnv;
      this.typeOfSource = processingEnv.getElementUtils().getTypeElement(Source.class.getName()).asType();
      this.typeOfPushSource = processingEnv.getElementUtils().getTypeElement(PushSource.class.getName()).asType();
      this.typeOfProcessor = processingEnv.getElementUtils().getTypeElement(Processor.class.getName()).asType();
      this.typeOfExecutor = processingEnv.getElementUtils().getTypeElement(Executor.class.getName()).asType();
      this.typeOfTarget = processingEnv.getElementUtils().getTypeElement(Target.class.getName()).asType();
   }

   public boolean process(Set annotations, RoundEnvironment roundEnv) {
      if (this.skipProcessor) {
         return true;
      } else {
         Iterator var3 = roundEnv.getElementsAnnotatedWith(StageDef.class).iterator();

         Element e;
         String className;
         while(var3.hasNext()) {
            e = (Element)var3.next();
            StageDef stageDef = (StageDef)e.getAnnotation(StageDef.class);
            if (e.getKind().isClass()) {
               className = ((TypeElement)e).getQualifiedName().toString();
               this.stagesClasses.add(className);
               boolean statsAggregatorStage = e.getAnnotation(StatsAggregatorStage.class) != null;
               boolean errorStage = e.getAnnotation(ErrorStage.class) != null;
               boolean connectionVerifier = false;
               HideStage hideStageAnnotation = (HideStage)e.getAnnotation(HideStage.class);
               if (hideStageAnnotation != null) {
                  connectionVerifier = Arrays.stream(hideStageAnnotation.value()).anyMatch((h) -> {
                     return h == HideStage.Type.CONNECTION_VERIFIER;
                  });
               }

               this.stageDefJsonList.add(this.stageDefToJson(stageDef, getStageName(className), this.extractStageType(e.asType()), statsAggregatorStage, errorStage, connectionVerifier));
            } else {
               this.printError("'{}' is not a class, cannot be @StageDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(LineagePublisherDef.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               this.lineagePublishersClasses.add(((TypeElement)e).getQualifiedName().toString());
            } else {
               this.printError("'{}' is not a class, cannot be @LineagePublisherDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(ServiceDef.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               this.servicesClasses.add(((TypeElement)e).getQualifiedName().toString());
            } else {
               this.printError("'{}' is not a class, cannot be @ServiceDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(CredentialStoreDef.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               CredentialStoreDef credentialStoreDef = (CredentialStoreDef)e.getAnnotation(CredentialStoreDef.class);
               className = ((TypeElement)e).getQualifiedName().toString();
               this.credentialStoreClasses.add(className);
               this.credentialStoreDefJsonList.add(this.credentialStoreDefToJson(credentialStoreDef, getStageName(className)));
            } else {
               this.printError("'{}' is not a class, cannot be @CredentialStoreDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(InterceptorDef.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               this.interceptorClasses.add(((TypeElement)e).getQualifiedName().toString());
            } else {
               this.printError("'{}' is not a class, cannot be @InterceptorDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(StageLibraryDelegateDef.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               this.delegateCLasses.add(((TypeElement)e).getQualifiedName().toString());
            } else {
               this.printError("'{}' is not a class, cannot be @InterceptorDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(ElDef.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               this.elDefClasses.add(((TypeElement)e).getQualifiedName().toString());
            } else {
               this.printError("'{}' is not a class, cannot be @ELDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(GenerateResourceBundle.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               this.bundleClasses.add(((TypeElement)e).getQualifiedName().toString());
            } else {
               this.printError("'{}' is not a class, cannot be @GenerateResourceBundle annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(ConnectionDef.class).iterator();

         String className;
         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               className = ((TypeElement)e).getQualifiedName().toString();
               this.connectionsClasses.add(className);
               ConnectionDef connectionDef = (ConnectionDef)e.getAnnotation(ConnectionDef.class);
               this.connectionDefJsonList.add(this.connectionDefToJson(connectionDef, getStageName(className)));
            } else {
               this.printError("'{}' is not a class, cannot be @ConnectionDef annotated", e);
               this.error = true;
            }
         }

         var3 = roundEnv.getElementsAnnotatedWith(ConnectionVerifierDef.class).iterator();

         while(var3.hasNext()) {
            e = (Element)var3.next();
            if (e.getKind().isClass()) {
               className = ((TypeElement)e).getQualifiedName().toString();
               this.connectionVerifiersClasses.add(className);
            } else {
               this.printError("'{}' is not a class, cannot be @ConnectionVerifierDef annotated", e);
               this.error = true;
            }
         }

         if (roundEnv.processingOver() && !this.error) {
            this.generateFiles();
         }

         return true;
      }
   }

   private void printError(String template, Object... args) {
      this.processingEnv.getMessager().printMessage(Kind.ERROR, Utils.format(template, args));
   }

   private void generateFiles() {
      this.generateFile("PipelineStages.json", this.stagesClasses, "  \"", "\"");
      this.generateFile("LineagePublishers.json", this.lineagePublishersClasses, "  \"", "\"");
      this.generateFile("Services.json", this.servicesClasses, "  \"", "\"");
      this.generateFile("ElDefinitions.json", this.elDefClasses, "  \"", "\"");
      this.generateFile("datacollector-resource-bundles.json", this.bundleClasses, "  \"", "\"");
      this.generateFile("CredentialStores.json", this.credentialStoreClasses, "  \"", "\"");
      this.generateFile("Interceptors.json", this.interceptorClasses, "  \"", "\"");
      this.generateFile("Delegates.json", this.delegateCLasses, "  \"", "\"");
      this.generateFile("StageDefList.json", this.stageDefJsonList, " ", "");
      this.generateFile("ConnectionDefList.json", this.connectionDefJsonList, " ", "");
      this.generateFile("CredentialStoreDefList.json", this.credentialStoreDefJsonList, " ", "");
      this.generateFile("Connections.json", this.connectionsClasses, "  \"", "\"");
      this.generateFile("ConnectionVerifiers.json", this.connectionVerifiersClasses, "  \"", "\"");
   }

   static String toJson(List elements) {
      return toJson(elements, "  \"", "\"");
   }

   private static String toJson(List elements, String prefix, String postfix) {
      StringBuilder sb = new StringBuilder();
      sb.append("[");
      String separator = "\n";

      for(Iterator var5 = elements.iterator(); var5.hasNext(); separator = ",\n") {
         String e = (String)var5.next();
         sb.append(separator).append(prefix).append(e).append(postfix);
      }

      sb.append("\n]\n");
      return sb.toString();
   }

   private void generateFile(String fileName, List elements, String prefix, String postfix) {
      try {
         FileObject resource = this.processingEnv.getFiler().createResource(StandardLocation.CLASS_OUTPUT, "", fileName, new Element[0]);
         Writer writer = new OutputStreamWriter(resource.openOutputStream());

         try {
            writer.write(toJson(elements, prefix, postfix));
         } catch (Throwable var10) {
            try {
               writer.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         writer.close();
      } catch (IOException var11) {
         this.printError("Could not create/write '{}' file: {}", var11.toString());
      }

   }

   private String stageDefToJson(StageDef stageDef, String stageName, StageType stageType, boolean statsAggregatorStage, boolean errorStage, boolean connectionVerifier) {
      StringBuilder sb = new StringBuilder();
      sb.append("{\n");
      sb.append("\t\"").append("name").append("\"").append(": \"").append(stageName).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("type").append("\"").append(": \"").append(stageType).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("label").append("\"").append(": \"").append(stageDef.label()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("description").append("\"").append(": \"").append(stageDef.description()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("version").append("\"").append(": ").append(stageDef.version());
      sb.append(",\n");
      sb.append("\t\"").append("statsAggregatorStage").append("\"").append(": ").append(statsAggregatorStage);
      sb.append(",\n");
      sb.append("\t\"").append("errorStage").append("\"").append(": ").append(errorStage);
      sb.append(",\n");
      sb.append("\t\"").append("beta").append("\"").append(": ").append(stageDef.beta());
      sb.append(",\n");
      sb.append("\t\"").append("tags").append("\"").append(": [");
      if (stageDef.tags().length > 0) {
         sb.append((String)Arrays.stream(stageDef.tags()).collect(Collectors.joining("\", \"", "\"", "\"")));
      }

      sb.append("]");
      sb.append(",\n");
      sb.append("\t\"").append("onlineHelpRefUrl").append("\"").append(": \"").append(stageDef.onlineHelpRefUrl()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("icon").append("\"").append(": \"").append(stageDef.icon()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("connectionVerifierStage").append("\"").append(": ").append(connectionVerifier);
      sb.append("\n }");
      return sb.toString();
   }

   private StageType extractStageType(TypeMirror stageType) {
      Types typeUtils = this.processingEnv.getTypeUtils();
      StageType type;
      if (!typeUtils.isAssignable(stageType, this.typeOfSource) && !typeUtils.isAssignable(stageType, this.typeOfPushSource)) {
         if (typeUtils.isSubtype(stageType, this.typeOfProcessor)) {
            type = StageType.PROCESSOR;
         } else if (typeUtils.isSubtype(stageType, this.typeOfExecutor)) {
            type = StageType.EXECUTOR;
         } else if (typeUtils.isSubtype(stageType, this.typeOfTarget)) {
            type = StageType.TARGET;
         } else {
            type = null;
         }
      } else {
         type = StageType.SOURCE;
      }

      return type;
   }

   private static String getStageName(String className) {
      return className.replace(".", "_").replace("$", "_");
   }

   private String credentialStoreDefToJson(CredentialStoreDef credentialStoreDef, String credentialStoreName) {
      StringBuilder sb = new StringBuilder();
      sb.append("{\n");
      sb.append("\t\"").append("name").append("\"").append(": \"").append(credentialStoreName).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("label").append("\"").append(": \"").append(credentialStoreDef.label()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("description").append("\"").append(": \"").append(credentialStoreDef.description()).append("\"");
      sb.append("\n }");
      return sb.toString();
   }

   private String connectionDefToJson(ConnectionDef connectionDef, String stageName) {
      StringBuilder sb = new StringBuilder();
      sb.append("{\n");
      sb.append("\t\"").append("name").append("\"").append(": \"").append(stageName).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("type").append("\"").append(": \"").append(connectionDef.type()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("label").append("\"").append(": \"").append(connectionDef.label()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("description").append("\"").append(": \"").append(connectionDef.description()).append("\"");
      sb.append(",\n");
      sb.append("\t\"").append("version").append("\"").append(": ").append(connectionDef.version());
      sb.append("\n }");
      return sb.toString();
   }
}
