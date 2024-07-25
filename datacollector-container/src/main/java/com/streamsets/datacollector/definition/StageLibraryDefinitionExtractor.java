package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.stagelibrary.StageLibraryUtils;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class StageLibraryDefinitionExtractor {
   private static final Logger LOG = LoggerFactory.getLogger(StageLibraryDefinitionExtractor.class);
   public static final String DATA_COLLECTOR_LIBRARY_PROPERTIES = "data-collector-library.properties";
   private static final StageLibraryDefinitionExtractor EXTRACTOR = new StageLibraryDefinitionExtractor() {
   };

   public static StageLibraryDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public List validate(ClassLoader classLoader) {
      List errors = new ArrayList();
      String libraryName = StageLibraryUtils.getLibraryName(classLoader);

      try {
         InputStream inputStream = classLoader.getResourceAsStream("data-collector-library.properties");

         try {
            if (inputStream != null) {
               (new Properties()).load(inputStream);
            } else {
               LOG.warn(DefinitionError.DEF_400.getMessage(), libraryName, "data-collector-library.properties");
            }
         } catch (Throwable var8) {
            if (inputStream != null) {
               try {
                  inputStream.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (inputStream != null) {
            inputStream.close();
         }
      } catch (IOException var9) {
         errors.add(new ErrorMessage(DefinitionError.DEF_401, new Object[]{libraryName, "data-collector-library.properties", var9.toString()}));
      }

      return errors;
   }

   public StageLibraryDefinition extract(ClassLoader classLoader) {
      List errors = this.validate(classLoader);
      if (errors.isEmpty()) {
         String libraryName = StageLibraryUtils.getLibraryName(classLoader);
         String libraryLabel = StageLibraryUtils.getLibraryLabel(classLoader);
         Properties libraryProps = new Properties();

         try {
            InputStream inputStream = classLoader.getResourceAsStream("data-collector-library.properties");

            try {
               if (inputStream != null) {
                  libraryProps.load(inputStream);
               }
            } catch (Throwable var16) {
               if (inputStream != null) {
                  try {
                     inputStream.close();
                  } catch (Throwable var14) {
                     var16.addSuppressed(var14);
                  }
               }

               throw var16;
            }

            if (inputStream != null) {
               inputStream.close();
            }
         } catch (IOException var19) {
            throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var19.toString()}), var19);
         }

         List elClasses = new ArrayList();

         List elList;
         try {
            Enumeration resources = classLoader.getResources("ElDefinitions.json");

            while(resources.hasMoreElements()) {
               URL url = (URL)resources.nextElement();
               InputStream is = url.openStream();

               try {
                  elList = (List)ObjectMapperFactory.get().readValue(is, List.class);
                  Iterator var11 = elList.iterator();

                  while(var11.hasNext()) {
                     String className = (String)var11.next();
                     Class klass = classLoader.loadClass(className);
                     elClasses.add(klass);
                  }
               } catch (Throwable var17) {
                  if (is != null) {
                     try {
                        is.close();
                     } catch (Throwable var15) {
                        var17.addSuppressed(var15);
                     }
                  }

                  throw var17;
               }

               if (is != null) {
                  is.close();
               }
            }
         } catch (ClassNotFoundException | IOException var18) {
            throw new RuntimeException(Utils.format("Could not load EL definitions from '{}', {}", new Object[]{classLoader, var18.toString()}), var18);
         }

         Class[] elClassesArr = (Class[])elClasses.toArray(new Class[elClasses.size()]);
         Object contextMsg = Utils.formatL("Stage library [{}] EL definitions", new Object[]{classLoader});
         List functionDefs = ConcreteELDefinitionExtractor.get().extractFunctions(elClassesArr, contextMsg);
         elList = ConcreteELDefinitionExtractor.get().extractConstants(elClassesArr, contextMsg);
         return new StageLibraryDefinition(classLoader, libraryName, libraryLabel, libraryProps, elClassesArr, functionDefs, elList);
      } else {
         throw new IllegalArgumentException(Utils.format("Invalid Stage library: {}", new Object[]{errors}));
      }
   }
}
