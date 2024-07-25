package com.streamsets.pipeline.lib.properties;

import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public interface PropertiesBackedEnum {
   String PROPERTIES_SUFFIX = ".properties";

   Properties getProperties();

   String getKey();

   void setKey(String var1);

   String getValue();

   void setValue(String var1);

   default String value() {
      this.loadValue();
      return this.getValue();
   }

   default void loadValue() {
      if (this.getValue() == null) {
         if (this.getProperties().isEmpty()) {
            this.loadProperties();
         }

         this.setValue(this.getProperties().getProperty(this.getKey()));
         if (this.getValue() == null) {
            throw new StageException(EnumError.ENUM_002, new Object[]{this.getKey(), this.buildPropertiesName()});
         }
      }

   }

   default void loadProperties() {
      synchronized(this.getClass()) {
         if (this.getProperties().isEmpty()) {
            String resource = this.buildPropertiesName();

            try {
               InputStream input = this.getClass().getResourceAsStream(resource);

               try {
                  if (input == null) {
                     throw new StageException(EnumError.ENUM_000, new Object[]{resource});
                  }

                  this.getProperties().load(input);
               } catch (Throwable var8) {
                  if (input != null) {
                     try {
                        input.close();
                     } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                     }
                  }

                  throw var8;
               }

               if (input != null) {
                  input.close();
               }
            } catch (IOException var9) {
               throw new StageException(EnumError.ENUM_001, new Object[]{resource, var9});
            }

         }
      }
   }

   default String buildPropertiesName() {
      return this.getClass().getSimpleName() + ".properties";
   }
}
