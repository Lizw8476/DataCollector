package com.streamsets.datacollector.bundles;

import java.io.IOException;
import java.io.Writer;
import java.util.Iterator;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import javax.tools.Diagnostic.Kind;

@SupportedAnnotationTypes({"com.streamsets.datacollector.bundles.BundleContentGeneratorDef"})
public class SupportBundleContentGeneratorProcessor extends AbstractProcessor {
   public static final String RESOURCE_NAME = "support-bundle-list";

   public boolean process(Set annotations, RoundEnvironment roundEnv) {
      Set elements = roundEnv.getElementsAnnotatedWith(BundleContentGeneratorDef.class);
      if (elements != null && elements.size() == 0) {
         return true;
      } else {
         try {
            FileObject file = this.processingEnv.getFiler().createResource(StandardLocation.CLASS_OUTPUT, "", "support-bundle-list", new Element[0]);
            Writer writer = file.openWriter();

            try {
               Iterator var6 = elements.iterator();

               while(var6.hasNext()) {
                  Element element = (Element)var6.next();
                  if (element.getKind() != ElementKind.CLASS) {
                     this.processingEnv.getMessager().printMessage(Kind.ERROR, "Skipping not a class object " + element.toString());
                  } else {
                     writer.append(element.toString());
                     writer.append("\n");
                  }
               }
            } catch (Throwable var9) {
               if (writer != null) {
                  try {
                     writer.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (writer != null) {
               writer.close();
            }

            return true;
         } catch (IOException var10) {
            this.processingEnv.getMessager().printMessage(Kind.ERROR, "Can't generate descriptor " + var10.getMessage());
            return false;
         }
      }
   }
}
