package com.streamsets.pipeline.stage.processor.base64;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.tuple.ImmutablePair;

@StageDef(
   version = 2,
   label = "Base64 Field Encoder",
   icon = "base64encoder.png",
   description = "Encodes a Byte Array field into a Base64 encoded Byte Array",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/Base64EncodingDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_ekg_ppy_kv"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class Base64EncodingDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Fields to Encode",
      description = "List of Byte Array field that are to be encoded.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "BASE64"
   )
   @ListBeanModel
   public List<Base64FieldConfigBean> fieldsToEncode;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "URL Safe",
      description = "Encode the field so that it can be safely sent in a URL",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "BASE64"
   )
   public boolean urlSafe;

   protected Processor createProcessor() {
      List fieldsToEncodeList = (List)this.fieldsToEncode.stream().map((field) -> {
         return new ImmutablePair(field.originFieldPath, field.resultFieldPath);
      }).collect(Collectors.toList());
      return new Base64EncodingProcessor(fieldsToEncodeList, this.urlSafe);
   }
}
