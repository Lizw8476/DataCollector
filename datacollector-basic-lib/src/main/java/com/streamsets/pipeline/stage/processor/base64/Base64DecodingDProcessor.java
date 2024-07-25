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
   label = "Base64 Field Decoder",
   icon = "base64decoder.png",
   description = "Decodes a Base64 encoded Byte Array field",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/Base64DecodingDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pnn_5py_kv"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class Base64DecodingDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Fields to Decode",
      description = "List of Base64 encoded Byte Array field that are to be decoded.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "BASE64"
   )
   @ListBeanModel
   public List<Base64FieldConfigBean> fieldsToDecode;

   protected Processor createProcessor() {
      List fieldsToDecodeList = (List)this.fieldsToDecode.stream().map((field) -> {
         return new ImmutablePair(field.originFieldPath, field.resultFieldPath);
      }).collect(Collectors.toList());
      return new Base64DecodingProcessor(fieldsToDecodeList);
   }
}
