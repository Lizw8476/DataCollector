package com.streamsets.pipeline.lib.offset;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.json.JsonModel;
import java.io.IOException;
import java.lang.reflect.Field;
import java.time.ZonedDateTime;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.OffsetEL;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OffsetManager {
   private static final Logger LOG = LoggerFactory.getLogger(OffsetManager.class);
   private static final OffsetDictionary offsetDictionary = new OffsetDictionary();
   private final Class rootClass;
   private final Class stageClass;
   private Map mappingParameters;
   private String currentOffsetString;
   private Offset currentOffsetEntity;

   public OffsetManager(Class rootClass, Class stageClass) {
      this(rootClass, stageClass, null);
   }

   public OffsetManager(Class rootClass, Class stageClass, Map mappingParameters) {
      offsetDictionary.loadChain(rootClass);
      this.rootClass = rootClass;
      this.stageClass = stageClass;
      this.mappingParameters = mappingParameters;
      this.init();
   }

   public OffsetManager init() {
      this.currentOffsetString = null;
      this.currentOffsetEntity = this.defaultRootOffset();
      return this;
   }

   private OffsetHandler handler(Offset offsetEntity) {
      return offsetDictionary.getOffsetHandler(this.rootClass, offsetEntity.getClass());
   }

   private OffsetHandler handler(Class offsetEntityClass) {
      return offsetDictionary.getOffsetHandler(this.rootClass, offsetEntityClass);
   }

   public Offset deserialize(String offsetString) {
      Offset offsetEntity;
      if (StringUtils.isBlank(offsetString)) {
         offsetEntity = this.defaultRootOffset();
      } else if (Objects.equals(offsetString, this.currentOffsetString)) {
         offsetEntity = this.currentOffsetEntity;
      } else {
         offsetEntity = this.deserializeStandard(offsetString);
         if (offsetEntity == null) {
            offsetEntity = this.deserializeLegacy(offsetString);
         }
      }

      return offsetEntity;
   }

   private Offset deserializeStandard(String offsetString) {
      Offset offsetEntity = null;

      try {
         JsonModel offsetModel = OffsetHelper.MAPPER.loadValue(offsetString);
         if (offsetModel != null) {
            Class offsetClass = this.obtainOffsetClass(offsetModel, offsetString);

            try {
               this.mappingParameters.put("$classLoader", this.getStageClass().getClassLoader());
               offsetEntity = (Offset)offsetModel.readValue(offsetClass, this.mappingParameters);
            } catch (IOException var6) {
               throw new StageException(OffsetError.OFFSET_007, new Object[]{offsetClass.getName(), offsetString, var6});
            }
         }
      } catch (StageException var7) {
         LOG.info(String.format("Provided offset string is not a valid offset Json. Falling back to legacy mode: %s", offsetString));
      } catch (IOException var8) {
         LOG.info(String.format("Provided offset string is not an offset Json. Falling back to legacy mode: %s", offsetString));
      }

      return offsetEntity == null ? null : this.normalize(offsetEntity, offsetString);
   }

   private Offset deserializeLegacy(String offsetString) {
      Class offsetClass = null;
      Offset offsetEntity = null;
      Iterator chainedClassIterator = offsetDictionary.getChainedClassIterator(this.rootClass);

      while(chainedClassIterator.hasNext() && offsetEntity == null) {
         try {
            offsetClass = (Class)chainedClassIterator.next();
            offsetEntity = this.handler(offsetClass).deserializeLegacy(offsetString, this.mappingParameters);
            offsetEntity = this.normalize(offsetEntity, offsetString);
         } catch (OffsetException var6) {
            LOG.info(String.format("Provided offset string is not a valid offset Json and cannot be deserialized in legacy mode %s: %s", offsetClass.getName(), offsetString));
         }
      }

      if (offsetEntity == null) {
         throw new StageException(OffsetError.OFFSET_023, new Object[]{this.rootClass.getName(), offsetString});
      } else {
         return offsetEntity;
      }
   }

   private Offset normalize(Offset offsetEntity, String offsetString) {
      if (offsetEntity == null) {
         throw new StageException(OffsetError.OFFSET_002, new Object[]{offsetString});
      } else {
         this.loadMetadata(offsetEntity);
         offsetEntity = this.upgrade(offsetEntity);
         this.currentOffsetString = offsetString;
         this.currentOffsetEntity = offsetEntity;
         return this.currentOffsetEntity;
      }
   }

   private void loadMetadata(Offset offsetEntity) {
      offsetEntity.setStageClass(this.stageClass);
      offsetEntity.setOffsetVersion(offsetDictionary.findOffsetVersion(this.rootClass, offsetEntity.getClass()));
   }

   private Offset upgrade(Offset offsetEntity) {
      Offset originalOffsetEntity = offsetEntity;
      int versionsCardinal = offsetDictionary.getVersionsCardinal(this.rootClass);
      int iterations = 0;

      while(iterations < versionsCardinal) {
         Class nextOffsetEntityClass = offsetDictionary.findNextVersionClass(this.rootClass, offsetEntity.getClass());
         ++iterations;
         if (nextOffsetEntityClass == null) {
            offsetEntity = this.copy(offsetEntity);
            break;
         }

         offsetEntity = this.handler(nextOffsetEntityClass).upgrade(offsetEntity, this.mappingParameters);
         offsetEntity.setOffsetTime(originalOffsetEntity.getOffsetTime());
         this.loadMetadata(offsetEntity);
      }

      if (iterations > versionsCardinal) {
         throw new StageException(OffsetError.OFFSET_013, new Object[]{this.rootClass.getName()});
      } else {
         return offsetEntity;
      }
   }

   private Offset copy(Offset sourceOffsetEntity) {
      List<Field> offsetFields = offsetDictionary.getOffsetClassFields(this.rootClass, this.rootClass);

      Offset targetOffsetEntity;
      try {
         targetOffsetEntity = (Offset)this.rootClass.newInstance();
      } catch (InstantiationException var5) {
         throw new StageException(OffsetError.OFFSET_000, new Object[]{this.rootClass.getName(), var5});
      } catch (IllegalAccessException var6) {
         throw new StageException(OffsetError.OFFSET_001, new Object[]{this.rootClass.getName(), var6});
      }

      offsetFields.forEach((field) -> {
         try {
            field.set(targetOffsetEntity, field.get(sourceOffsetEntity));
         } catch (IllegalAccessException var5) {
            throw new StageException(OffsetError.OFFSET_020, new Object[]{sourceOffsetEntity.getClass().getName(), this.rootClass.getName(), var5});
         }
      });
      return targetOffsetEntity;
   }

   public String serialize() {
      try {
         this.currentOffsetEntity.setOffsetTime(ZonedDateTime.now());
         this.currentOffsetString = this.currentOffsetEntity.hasContent() ? OffsetHelper.MAPPER.writeValueAsString(this.currentOffsetEntity, this.mappingParameters) : null;
         return this.currentOffsetString;
      } catch (IOException var2) {
         throw new StageException(OffsetError.OFFSET_008, new Object[]{this.currentOffsetEntity.toString(), var2});
      }
   }

   public String serialize(Offset guestOffsetEntity) {
      try {
         guestOffsetEntity.setOffsetTime(ZonedDateTime.now());
         return guestOffsetEntity.hasContent() ? OffsetHelper.MAPPER.writeValueAsString(guestOffsetEntity, this.mappingParameters) : null;
      } catch (IOException var3) {
         throw new StageException(OffsetError.OFFSET_008, new Object[]{this.currentOffsetEntity.toString(), var3});
      }
   }

   private Offset defaultRootOffset() {
      try {
         Offset rootOffset = (Offset)this.rootClass.newInstance();
         this.loadMetadata(rootOffset);
         return rootOffset;
      } catch (InstantiationException var2) {
         throw new StageException(OffsetError.OFFSET_000, new Object[]{this.rootClass.getName(), var2});
      } catch (IllegalAccessException var3) {
         throw new StageException(OffsetError.OFFSET_001, new Object[]{this.rootClass.getName(), var3});
      }
   }

   private Class obtainOffsetClass(JsonModel offsetModel, String offsetString) {
      String offsetVersion = offsetModel.getKeyTextValue("offsetVersion");
      if (offsetVersion == null) {
         throw new StageException(OffsetError.OFFSET_004, new Object[]{offsetString});
      } else {
         Class offsetClass = offsetDictionary.findOffsetClass(this.rootClass, offsetVersion);
         if (offsetClass == null) {
            throw new StageException(OffsetError.OFFSET_003, new Object[]{this.rootClass.getName(), offsetVersion, offsetString});
         } else {
            return offsetClass;
         }
      }
   }

   public Class getRootClass() {
      return this.rootClass;
   }

   public Class getStageClass() {
      return this.stageClass;
   }

   public Map getMappingParameters() {
      return this.mappingParameters;
   }

   public OffsetManager setMappingParameters(Map mappingParameters) {
      this.mappingParameters = mappingParameters;
      return this;
   }

   public String getCurrentOffsetString() {
      return this.currentOffsetString;
   }

   public Offset getCurrentOffsetEntity() {
      return this.currentOffsetEntity;
   }
}
