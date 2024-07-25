package com.streamsets.pipeline.stage.destination.coap;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.coap.Errors;
import com.streamsets.pipeline.lib.coap.Groups;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Iterator;
import java.util.List;
import org.eclipse.californium.core.CoapClient;
import org.eclipse.californium.core.CoapResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CoapClientTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(CoapClientTarget.class);
   private static final String CONF_RESOURCE_URL = "conf.connection.resourceUrl";
   private final CoapClientTargetConfig conf;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private CoapClient coapClient;

   CoapClientTarget(CoapClientTargetConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (issues.size() == 0) {
         this.conf.dataGeneratorFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.COAP.name(), "conf.dataFormatConfig.", issues);
         this.generatorFactory = this.conf.dataGeneratorFormatConfig.getDataGeneratorFactory();

         try {
            this.coapClient = this.getCoapClient();
            if (!this.coapClient.ping()) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.COAP.toString(), "conf.connection.resourceUrl", Errors.COAP_03, new Object[]{"Ping to CoAP URL failed"}));
            }
         } catch (URISyntaxException var3) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.COAP.toString(), "conf.connection.resourceUrl", Errors.COAP_03, new Object[]{var3.getMessage()}));
         }
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         CoapResponse response = null;
         HttpMethod method = this.conf.coapMethod;
         int contentType = this.getContentType();

         try {
            if (method != HttpMethod.POST && method != HttpMethod.PUT) {
               if (method == HttpMethod.GET) {
                  response = this.coapClient.get();
               } else if (method == HttpMethod.DELETE) {
                  response = this.coapClient.delete();
               }
            } else {
               ByteArrayOutputStream byteBufferOutputStream = new ByteArrayOutputStream();
               DataGenerator dataGenerator = this.generatorFactory.getGenerator(byteBufferOutputStream);

               try {
                  dataGenerator.write(record);
                  dataGenerator.flush();
                  if (this.conf.dataFormat == DataFormat.TEXT) {
                     response = this.coapClient.post(byteBufferOutputStream.toString(), contentType);
                  } else {
                     response = this.coapClient.post(byteBufferOutputStream.toByteArray(), contentType);
                  }
               } catch (Throwable var12) {
                  if (dataGenerator != null) {
                     try {
                        dataGenerator.close();
                     } catch (Throwable var11) {
                        var12.addSuppressed(var11);
                     }
                  }

                  throw var12;
               }

               if (dataGenerator != null) {
                  dataGenerator.close();
               }
            }

            if (response == null) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.COAP_02, new Object[0]));
            } else if (!response.isSuccess()) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.COAP_00, new Object[]{response.getCode(), response.getResponseText()}));
            }
         } catch (Exception var13) {
            LOG.error(Errors.COAP_01.getMessage(), var13.toString(), var13);
            throw new OnRecordErrorException(record, Errors.COAP_01, new Object[]{var13.toString()});
         }
      }

   }

   private CoapClient getCoapClient() throws URISyntaxException {
      URI coapURI = new URI(this.conf.connection.resourceUrl);
      CoapClient coapClient = new CoapClient(coapURI);
      coapClient.setTimeout((long)this.conf.connectTimeoutMillis);
      if (this.conf.requestType == RequestType.NONCONFIRMABLE) {
         coapClient.useNONs();
      } else if (this.conf.requestType == RequestType.CONFIRMABLE) {
         coapClient.useCONs();
      }

      return coapClient;
   }

   private int getContentType() {
      switch (this.conf.dataFormat) {
         case TEXT:
            return 0;
         case BINARY:
            return 42;
         case JSON:
         case SDC_JSON:
         default:
            return 50;
      }
   }

   public void destroy() {
      super.destroy();
   }
}
