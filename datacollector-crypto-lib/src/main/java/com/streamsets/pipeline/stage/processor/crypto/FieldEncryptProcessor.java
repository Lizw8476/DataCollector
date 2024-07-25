package com.streamsets.pipeline.stage.processor.crypto;

import com.amazonaws.encryptionsdk.CryptoResult;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.lib.crypto.CryptoErrors;
import com.streamsets.pipeline.lib.crypto.FieldEncryptionException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

public class FieldEncryptProcessor extends SingleLaneRecordProcessor {
   private final FieldEncrypter encrypter;
   private ProcessorFieldEncryptConfig conf;
   private BiFunction prepare;
   private BiFunction checkInput;
   private Function createResultField;
   private ErrorRecordHandler errorRecordHandler;

   public FieldEncryptProcessor(ProcessorFieldEncryptConfig conf) {
      this.conf = conf;
      this.encrypter = new FieldEncrypter(conf, conf.mode);
   }

   protected List init() {
      List issues = super.init();
      this.encrypter.setContext((Processor.Context)this.getContext());
      this.encrypter.init(issues);
      FieldEncrypter var10001;
      if (this.conf.mode == EncryptionMode.ENCRYPT) {
         var10001 = this.encrypter;
         Objects.requireNonNull(var10001);
         this.prepare = var10001::prepareEncrypt;
         var10001 = this.encrypter;
         Objects.requireNonNull(var10001);
         this.checkInput = var10001::checkInputEncrypt;
         var10001 = this.encrypter;
         Objects.requireNonNull(var10001);
         this.createResultField = var10001::createResultFieldEncrypt;
      } else {
         this.prepare = (field, context) -> {
            return this.encrypter.prepareDecrypt(field);
         };
         var10001 = this.encrypter;
         Objects.requireNonNull(var10001);
         this.checkInput = var10001::checkInputDecrypt;
         var10001 = this.encrypter;
         Objects.requireNonNull(var10001);
         this.createResultField = var10001::createResultFieldDecrypt;
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      Map encryptionContext = new HashMap(this.conf.context);

      try {
         Iterator var4 = this.conf.fieldPaths.iterator();

         while(var4.hasNext()) {
            String fieldPath = (String)var4.next();
            Field field = record.get(fieldPath);
            if (field != null && field.getValue() != null) {
               Optional input = (Optional)this.checkInput.apply(record, field);
               if (!input.isPresent()) {
                  return;
               }

               try {
                  byte[] bytes = (byte[])this.prepare.apply((Field)input.get(), encryptionContext);
                  CryptoResult result = this.encrypter.process(bytes, encryptionContext);
                  field = (Field)this.createResultField.apply(result);
                  record.set(fieldPath, field);
               } catch (FieldEncryptionException var10) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, var10.getErrorCode(), var10.getParams()));
                  return;
               }
            }
         }
      } catch (Exception var11) {
         Throwables.propagateIfPossible(var11, StageException.class);
         throw new StageException(CryptoErrors.CRYPTO_07, new Object[]{var11.toString(), var11});
      }

      singleLaneBatchMaker.addRecord(record);
   }
}
