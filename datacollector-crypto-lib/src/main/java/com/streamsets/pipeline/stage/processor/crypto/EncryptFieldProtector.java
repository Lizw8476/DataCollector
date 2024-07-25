package com.streamsets.pipeline.stage.processor.crypto;

import com.amazonaws.encryptionsdk.CryptoResult;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FieldBatch;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.base.BaseFieldProcessor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

@StageDef(
   version = 1,
   label = "Encrypt Data",
   description = "Encrypt Fields",
   upgraderDef = "upgrader/EncryptFieldProtector.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_w3j_24j_cgb"
)
@ConfigGroups(ProtectorEncryptGroups.class)
@HideStage({Type.FIELD_PROCESSOR})
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
public class EncryptFieldProtector extends BaseFieldProcessor {
   @ConfigDefBean
   public ProtectorFieldEncryptConfig conf = new ProtectorFieldEncryptConfig();
   private FieldEncrypter encrypter;
   private BiFunction prepare;
   private Function createResultField;

   protected List init() {
      List issues = super.init();
      this.encrypter = new FieldEncrypter(this.conf, EncryptionMode.ENCRYPT);
      this.encrypter.setContext((Processor.Context)this.getContext());
      this.encrypter.init(issues);
      FieldEncrypter var10001 = this.encrypter;
      Objects.requireNonNull(var10001);
      this.prepare = var10001::prepareEncrypt;
      var10001 = this.encrypter;
      Objects.requireNonNull(var10001);
      this.createResultField = var10001::createResultFieldEncrypt;
      return issues;
   }

   public void process(FieldBatch batch) throws StageException {
      Map encryptionContext = new HashMap(this.conf.context);

      while(batch.next()) {
         Field field = batch.getField();
         if (field != null && field.getValue() != null) {
            Optional input = this.encrypter.checkInputEncrypt(field);
            if (!input.isPresent()) {
               return;
            }

            byte[] bytes = (byte[])this.prepare.apply((Field)input.get(), encryptionContext);
            CryptoResult result = this.encrypter.process(bytes, encryptionContext);
            Field encryptedField = (Field)this.createResultField.apply(result);
            batch.replace(encryptedField);
         }
      }

   }
}
