package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "Encrypt and Decrypt Fields",
   description = "Encrypts or decrypts field values",
   icon = "crypto.png",
   upgraderDef = "upgrader/FieldEncryptDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=ask_fyd_vcj_x2b"
)
@ConfigGroups(ProcessorEncryptGroups.class)
@GenerateResourceBundle
public class FieldEncryptDProcessor extends DProcessor {
   @ConfigDefBean
   public ProcessorFieldEncryptConfig conf = new ProcessorFieldEncryptConfig();

   protected Processor createProcessor() {
      return new FieldEncryptProcessor(this.conf);
   }
}
