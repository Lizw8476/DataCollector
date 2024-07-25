package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.task;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.web.service.adapter.WebClientOkHttp;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.condition.event.record.WebClientHttpRequestEvent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent.OkHttpTaskRetryAgent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean.StatusRecord;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean.TimeoutRecord;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientResponseDataConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientCommonHeaderConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientResponseDataConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientSecurityHeaderConfiguration;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.OkHttpData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.OkHttpHeaders;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.OkHttpReaction;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.OkHttpTaskOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskSpecification;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientReactionType;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.List;
import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import org.apache.commons.lang3.StringUtils;
import org.apache.parquet.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OkHttpBaseTask extends WebClientBaseTask {
   private static final Logger logger = LoggerFactory.getLogger(OkHttpBaseTask.class);
   private final WebClientOkHttp adapter;
   private final OkHttpTaskRetryAgent agent;

   public OkHttpBaseTask(WebClientRealm realm, WebClientOkHttp adapter, WebClientTaskSpecification specification) {
      super(realm, specification);
      this.adapter = adapter;
      this.agent = adapter.taskRetry(this.getRealm());
   }

   public OkHttpTaskRetryAgent agent() {
      return this.adapter.taskRetry(this.getRealm());
   }

   public OkHttpTaskRetryAgent getAgent() {
      return this.agent;
   }

   public void protocol() throws IOException {
      HttpUrl url = HttpUrl.parse(this.getSpecification().getEndpoint()).newBuilder().build();
      Request.Builder builder = (new Request.Builder()).url(url.toString());
      this.addSecurityHeaders(builder);
      this.addCommonHeaders(builder);
      if (this.getSpecification().getBody().isPresent()) {
         RequestBody body = RequestBody.create((String)this.getSpecification().getBody().get(), MediaType.parse((String)this.getSpecification().getContentType().get()));
         builder = builder.method(this.getSpecification().getMethod(), body);
      }

      this.getAgent().context().setRequest(builder.build());
      Call call = this.adapter.getClient().newCall(this.getAgent().context().getRequest());
      this.getAgent().context().setResponse(call.execute());
   }

   public Request.Builder addSecurityHeaders(Request.Builder builder) {
      List securityHeaders = this.getRealm().getConfiguration().request().securityHeaders();
      Iterator var3 = securityHeaders.iterator();

      while(var3.hasNext()) {
         WebClientSecurityHeaderConfiguration securityHeader = (WebClientSecurityHeaderConfiguration)var3.next();
         if (!Strings.isNullOrEmpty(securityHeader.securityHeaderName())) {
            builder.addHeader(securityHeader.securityHeaderName(), securityHeader.securityHeaderValue().get());
         }
      }

      return builder;
   }

   public Request.Builder addCommonHeaders(Request.Builder builder) {
      List commonHeaders = this.getRealm().getConfiguration().request().commonHeaders();
      Iterator var3 = commonHeaders.iterator();

      while(var3.hasNext()) {
         WebClientCommonHeaderConfiguration commonHeader = (WebClientCommonHeaderConfiguration)var3.next();
         if (!Strings.isNullOrEmpty(commonHeader.commonHeaderName())) {
            builder.addHeader(commonHeader.commonHeaderName(), commonHeader.commonHeaderValue());
         }
      }

      return builder;
   }

   public void outcome() {
      OkHttpReaction reaction = new OkHttpReaction();
      reaction.setStatus(this.getAgent().context().getResponse().code());
      checkForMaxDataLengthInBytes(this.getAgent().context().getResponse().body(), this.getRealm().getConfiguration().responseData());
      OkHttpData data = new OkHttpData(this.getRealm().getConfiguration().responseData().collectMode(), this.getAgent().context().getResponse().body());
      OkHttpHeaders headers = new OkHttpHeaders(this.getAgent().context().getResponse().headers().toMultimap());
      this.setOutcome(new OkHttpTaskOutcome(reaction, data, headers));
   }

   public static void checkForMaxDataLengthInBytes(ResponseBody data, WebClientResponseDataConfiguration responseDataConfiguration) {
      if (null == data) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0053, new Object[]{Thread.currentThread().getName()});
      } else {
         int bytesAllowed = -1;
         if (responseDataConfiguration instanceof WebClientResponseDataConfigurationBean) {
            WebClientResponseDataConfigurationBean responseDataConfigurationBean = (WebClientResponseDataConfigurationBean)responseDataConfiguration;
            bytesAllowed = responseDataConfigurationBean.dataFormatConfiguration.maxDataLen;
         }

         try {
            int actualMessageBytes = data.source().peek().readByteArray().length;
            if (bytesAllowed > 0 && actualMessageBytes > bytesAllowed) {
               throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0052, new Object[]{Thread.currentThread().getName()});
            }
         } catch (IOException var4) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0054, new Object[]{var4.toString(), Thread.currentThread().getName()});
         }
      }
   }

   public WebClientHttpRequestEvent composeResponseEvent() {
      String var10003 = this.getAgent().context().getRequest().url().toString();
      LocalDateTime var10004 = this.getAgent().context().getRequestInstant();
      WebClientReactionType var10006 = ((StatusRecord)this.getAgent().context().getState().getStatusRecord().get()).getReactionType();
      int var10007 = this.getAgent().context().getResponse().code();
      return new WebClientHttpRequestEvent("", var10003, var10004, -1L, var10006, "" + var10007 + (StringUtils.isBlank(this.getAgent().context().getResponse().message()) ? "<none>" : this.getAgent().context().getResponse().message()));
   }

   public WebClientHttpRequestEvent composeExceptionEvent() {
      String var10003 = this.getAgent().context().getRequest().url().toString();
      LocalDateTime var10004 = this.getAgent().context().getRequestInstant();
      WebClientReactionType var10006 = ((TimeoutRecord)this.getAgent().context().getState().getTimeoutRecord().get()).getReactionType();
      String var10007 = ((TimeoutRecord)this.getAgent().context().getState().getTimeoutRecord().get()).getTimeoutType().getLabel();
      return new WebClientHttpRequestEvent("", var10003, var10004, -1L, var10006, var10007 + ((TimeoutRecord)this.getAgent().context().getState().getTimeoutRecord().get()).getThrowable().getClass().getName() + ((TimeoutRecord)this.getAgent().context().getState().getTimeoutRecord().get()).getThrowable().getMessage());
   }
}
