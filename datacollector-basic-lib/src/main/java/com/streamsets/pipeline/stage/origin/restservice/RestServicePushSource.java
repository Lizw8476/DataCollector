package com.streamsets.pipeline.stage.origin.restservice;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.http.AbstractHttpReceiverServer;
import com.streamsets.pipeline.lib.httpsource.AbstractHttpServerPushSource;
import com.streamsets.pipeline.lib.httpsource.HttpSourceConfigs;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class RestServicePushSource extends AbstractHttpServerPushSource {
   public static final String REST_SERVICE_METRICS = "restService";
   public static final String API_ENDPOINT = "apiEndpoint";
   private final HttpSourceConfigs httpConfigs;
   private final DataFormat dataFormat;
   private final DataParserFormatConfig dataFormatConfig;
   private final ResponseConfigBean responseConfig;
   private RestServiceGatewayInfo gatewayInfo;
   private Map gaugeMap;

   RestServicePushSource(HttpSourceConfigs httpConfigs, int maxRequestSizeMB, DataFormat dataFormat, DataParserFormatConfig dataFormatConfig, ResponseConfigBean responseConfig) {
      super(httpConfigs, new RestServiceReceiver(httpConfigs, maxRequestSizeMB, dataFormatConfig, responseConfig));
      this.httpConfigs = httpConfigs;
      this.dataFormat = dataFormat;
      this.dataFormatConfig = dataFormatConfig;
      this.responseConfig = responseConfig;
   }

   protected List init() {
      List issues = this.getHttpConfigs().init(this.getContext());
      this.dataFormatConfig.stringBuilderPoolSize = this.httpConfigs.getMaxConcurrentRequests();
      this.dataFormatConfig.init(this.getContext(), this.dataFormat, Groups.DATA_FORMAT.name(), "dataFormatConfig", DataFormatConstants.MAX_OVERRUN_LIMIT, issues);
      this.responseConfig.dataGeneratorFormatConfig.init(this.getContext(), this.responseConfig.dataFormat, Groups.HTTP_RESPONSE.name(), "responseConfig.dataGeneratorFormatConfig", issues);
      issues.addAll(this.getReceiver().init(this.getContext()));
      if (issues.isEmpty()) {
         issues.addAll(super.init());
      }

      if (this.httpConfigs.useApiGateway()) {
         String secret = UUID.randomUUID().toString();
         this.httpConfigs.setGatewaySecret(secret);
         this.gatewayInfo = new RestServiceGatewayInfo(((PushSource.Context)this.getContext()).getPipelineId(), this.httpConfigs.getGatewayServiceName(), this.httpConfigs.getNeedGatewayAuth(), secret);
      }

      this.gaugeMap = (Map)((PushSource.Context)this.getContext()).createGauge("restService").getValue();
      return issues;
   }

   protected AbstractHttpReceiverServer getHttpReceiver() {
      return new RestServiceReceiverServer(this.httpConfigs, this.getReceiver(), this.getErrorQueue());
   }

   protected void onServerStart(String serverUrl) {
      if (this.gatewayInfo != null) {
         this.gatewayInfo.setServiceUrl(serverUrl);
         String gatewayEndpoint = ((PushSource.Context)this.getContext()).registerApiGateway(this.gatewayInfo);
         this.gaugeMap.put("apiEndpoint", gatewayEndpoint);
      } else {
         this.gaugeMap.put("apiEndpoint", serverUrl);
      }

   }

   public void destroy() {
      super.destroy();
      if (this.gatewayInfo != null) {
         ((PushSource.Context)this.getContext()).unregisterApiGateway(this.gatewayInfo);
      }

      this.getReceiver().destroy();
      this.httpConfigs.destroy();
   }
}
