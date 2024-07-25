package com.streamsets.pipeline.stage.destination.splunk;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.stage.destination.http.HttpClientTarget;
import com.streamsets.pipeline.stage.destination.http.HttpClientTargetConfig;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.util.ArrayList;
import java.util.List;

public class SplunkTarget extends HttpClientTarget {
   SplunkTargetConfig conf;
   HttpClientTargetConfig httpConf;

   SplunkTarget(SplunkTargetConfig conf, HttpClientTargetConfig httpConf) {
      super(httpConf);
      this.conf = conf;
      this.httpConf = httpConf;
   }

   protected List init() {
      this.httpConf.dataFormat = DataFormat.JSON;
      this.httpConf.dataGeneratorFormatConfig = new DataGeneratorFormatConfig();
      this.httpConf.dataGeneratorFormatConfig.jsonMode = JsonMode.MULTIPLE_OBJECTS;
      this.httpConf.headers = this.conf.client.headers;
      if (!this.conf.splunkEndpoint.endsWith("/")) {
         StringBuilder var10000 = new StringBuilder();
         SplunkTargetConfig var10002 = this.conf;
         var10002.splunkEndpoint = var10000.append(var10002.splunkEndpoint).append("/").toString();
      }

      this.httpConf.resourceUrl = this.conf.splunkEndpoint + "services/collector";

      try {
         this.httpConf.headers.put("Authorization", "Splunk " + this.conf.splunkToken.get());
      } catch (StageException var3) {
         List issues = new ArrayList();
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.SPLUNK.name(), "conf.splunkToken", Errors.HTTP_29, new Object[]{"Splunk Token", var3.toString()}));
         return issues;
      }

      this.httpConf.httpMethod = HttpMethod.POST;
      this.httpConf.singleRequestPerBatch = true;
      this.httpConf.client.transferEncoding = this.conf.client.transferEncoding;
      this.httpConf.client.httpCompression = this.conf.client.httpCompression;
      this.httpConf.client.connectTimeoutMillis = this.conf.client.connectTimeoutMillis;
      this.httpConf.client.readTimeoutMillis = this.conf.client.readTimeoutMillis;
      this.httpConf.client.useProxy = this.conf.client.useProxy;
      this.httpConf.client.proxy = this.conf.client.proxy;
      this.httpConf.client.tlsConfig = this.conf.client.tlsConfig;
      this.httpConf.client.requestLoggingConfig = this.conf.client.requestLoggingConfig;
      return super.init();
   }
}
