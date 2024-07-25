package com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract;

import com.streamsets.pipeline.stage.webclient.common.condition.event.record.WebClientHttpRequestEvent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent.TaskRetryAgent;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskSpecification;
import com.streamsets.pipeline.stage.webclient.common.threading.SlicingSupplier;
import java.io.IOException;

public interface WebClientTask extends SlicingSupplier, AutoCloseable {
   WebClientRealm getRealm();

   WebClientTaskSpecification getSpecification();

   TaskRetryAgent agent();

   TaskRetryAgent getAgent();

   WebClientTaskOutcome getOutcome();

   void setOutcome(WebClientTaskOutcome var1);

   WebClientTask apply() throws IOException;

   void protocol() throws IOException;

   void outcome() throws IOException;

   void hasMoreData();

   void processResponse();

   void processRecord();

   void processError();

   void processException();

   void processEvent();

   WebClientHttpRequestEvent composeResponseEvent();

   WebClientHttpRequestEvent composeExceptionEvent();
}
