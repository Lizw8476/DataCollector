package com.streamsets.datacollector.event.binding;

import com.streamsets.datacollector.event.dto.AckEvent;
import com.streamsets.datacollector.event.dto.BlobDeleteEvent;
import com.streamsets.datacollector.event.dto.BlobDeleteVersionEvent;
import com.streamsets.datacollector.event.dto.BlobStoreEvent;
import com.streamsets.datacollector.event.dto.ClientEvent;
import com.streamsets.datacollector.event.dto.DisconnectedSsoCredentialsEvent;
import com.streamsets.datacollector.event.dto.PingFrequencyAdjustmentEvent;
import com.streamsets.datacollector.event.dto.PipelineDeleteEvent;
import com.streamsets.datacollector.event.dto.PipelineHistoryDeleteEvent;
import com.streamsets.datacollector.event.dto.PipelinePreviewEvent;
import com.streamsets.datacollector.event.dto.PipelineResetEvent;
import com.streamsets.datacollector.event.dto.PipelineSaveEvent;
import com.streamsets.datacollector.event.dto.PipelineSaveRulesEvent;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.event.dto.PipelineStatusEvent;
import com.streamsets.datacollector.event.dto.PipelineStatusEvents;
import com.streamsets.datacollector.event.dto.PipelineStopAndDeleteEvent;
import com.streamsets.datacollector.event.dto.PipelineStopEvent;
import com.streamsets.datacollector.event.dto.PipelineValidateEvent;
import com.streamsets.datacollector.event.dto.RestartEngineEvent;
import com.streamsets.datacollector.event.dto.SDCInfoEvent;
import com.streamsets.datacollector.event.dto.SDCProcessMetricsEvent;
import com.streamsets.datacollector.event.dto.SaveConfigurationEvent;
import com.streamsets.datacollector.event.dto.ServerEvent;
import com.streamsets.datacollector.event.dto.ShutdownEngineEvent;
import com.streamsets.datacollector.event.dto.SyncAclEvent;
import com.streamsets.datacollector.event.json.AckEventJson;
import com.streamsets.datacollector.event.json.BlobDeleteEventJson;
import com.streamsets.datacollector.event.json.BlobDeleteVersionEventJson;
import com.streamsets.datacollector.event.json.BlobStoreEventJson;
import com.streamsets.datacollector.event.json.ClientEventJson;
import com.streamsets.datacollector.event.json.DisconnectedSsoCredentialsEventJson;
import com.streamsets.datacollector.event.json.PingFrequencyAdjustmentEventJson;
import com.streamsets.datacollector.event.json.PipelineDeleteEventJson;
import com.streamsets.datacollector.event.json.PipelineHistoryDeleteEventJson;
import com.streamsets.datacollector.event.json.PipelinePreviewEventJson;
import com.streamsets.datacollector.event.json.PipelineResetEventJson;
import com.streamsets.datacollector.event.json.PipelineSaveEventJson;
import com.streamsets.datacollector.event.json.PipelineSaveRulesEventJson;
import com.streamsets.datacollector.event.json.PipelineStartEventJson;
import com.streamsets.datacollector.event.json.PipelineStatusEventJson;
import com.streamsets.datacollector.event.json.PipelineStatusEventsJson;
import com.streamsets.datacollector.event.json.PipelineStopAndDeleteEventJson;
import com.streamsets.datacollector.event.json.PipelineStopEventJson;
import com.streamsets.datacollector.event.json.PipelineValidateEventJson;
import com.streamsets.datacollector.event.json.RestartEngineEventJson;
import com.streamsets.datacollector.event.json.SDCInfoEventJson;
import com.streamsets.datacollector.event.json.SDCProcessMetricsEventJson;
import com.streamsets.datacollector.event.json.SaveConfigurationEventJson;
import com.streamsets.datacollector.event.json.ServerEventJson;
import com.streamsets.datacollector.event.json.ShutdownEngineEventJson;
import com.streamsets.datacollector.event.json.SyncAclEventJson;
import com.streamsets.lib.security.http.DisconnectedSecurityInfo;
import fr.xebia.extras.selma.Mapper;
import fr.xebia.extras.selma.Maps;
import fr.xebia.extras.selma.Selma;

@Mapper
public abstract class MessagingDtoJsonMapper {
   public static final MessagingDtoJsonMapper INSTANCE = (MessagingDtoJsonMapper)Selma.builder(MessagingDtoJsonMapper.class).build();

   public abstract PipelineSaveEventJson toPipelineSaveEventJson(PipelineSaveEvent var1);

   public abstract PipelineSaveEvent asPipelineSaveEventDto(PipelineSaveEventJson var1);

   public abstract PipelineSaveRulesEventJson toPipelineSaveRulesEventJson(PipelineSaveRulesEvent var1);

   public abstract PipelineSaveRulesEvent asPipelineSaveRulesEventDto(PipelineSaveRulesEventJson var1);

   public abstract PipelineStopAndDeleteEventJson toPipelineStopAndDeleteEventJson(PipelineStopAndDeleteEvent var1);

   public abstract PipelineStartEvent asPipelineStartEventDto(PipelineStartEventJson var1);

   public abstract PipelineStartEventJson toPipelineStartEventJson(PipelineStartEvent var1);

   public abstract RestartEngineEvent asRestartEngineEventDto(RestartEngineEventJson var1);

   public abstract RestartEngineEventJson toRestartEngineEventJson(RestartEngineEvent var1);

   public abstract ShutdownEngineEvent asShutdownEngineEventDto(ShutdownEngineEventJson var1);

   public abstract ShutdownEngineEventJson toShutdownEngineEventJson(ShutdownEngineEvent var1);

   public abstract PipelineStartEvent.InterceptorConfiguration asInterceptorConfigurationDto(PipelineStartEventJson.InterceptorConfigurationJson var1);

   public abstract PipelineStartEventJson.InterceptorConfigurationJson toInterceptorConfigurationJson(PipelineStartEvent.InterceptorConfiguration var1);

   public abstract PipelineStopAndDeleteEvent asPipelineStopAndDeleteEventDto(PipelineStopAndDeleteEventJson var1);

   public abstract DisconnectedSsoCredentialsEvent.Entry asDisconectedSsoCredentialsDto(DisconnectedSsoCredentialsEventJson.EntryJson var1);

   public abstract DisconnectedSsoCredentialsEvent asDisconectedSsoCredentialsDto(DisconnectedSsoCredentialsEventJson var1);

   public abstract DisconnectedSsoCredentialsEventJson.EntryJson toDisconectedSsoCredentialsJson(DisconnectedSsoCredentialsEvent.Entry var1);

   public abstract DisconnectedSsoCredentialsEventJson toDisconectedSsoCredentialsJson(DisconnectedSsoCredentialsEvent var1);

   public abstract PingFrequencyAdjustmentEventJson toPingFrequencyAdjustmentEventJson(PingFrequencyAdjustmentEvent var1);

   public abstract PingFrequencyAdjustmentEvent asPingFrequencyAdjustmentEventDto(PingFrequencyAdjustmentEventJson var1);

   public abstract AckEventJson toAckEventJson(AckEvent var1);

   public abstract AckEvent asAckEventDto(AckEventJson var1);
   public abstract PipelineStatusEventJson toPipelineStatusEventJson(PipelineStatusEvent var1);
   public abstract PipelineStatusEvent asPipelineStatusEventDto(PipelineStatusEventJson var1);
   public abstract PipelineStatusEvents asPipelineStatusEventsDto(PipelineStatusEventsJson var1);
   public abstract PipelineStatusEventsJson toPipelineStatusEventsJson(PipelineStatusEvents var1);
   public abstract SDCInfoEvent asSDCInfoEventDto(SDCInfoEventJson var1);

   public abstract SDCInfoEventJson toSDCInfoEventJson(SDCInfoEvent var1);

   public abstract SDCProcessMetricsEvent asSDCMetricsEventDto(SDCProcessMetricsEventJson var1);

   public abstract SDCProcessMetricsEventJson toSDCMetricsEventJson(SDCProcessMetricsEvent var1);

   public abstract SyncAclEventJson toSyncAclEventJson(SyncAclEvent var1);

   public abstract DisconnectedSsoCredentialsEvent toJson(DisconnectedSecurityInfo var1);

   public abstract SyncAclEvent asSyncAclEventDto(SyncAclEventJson var1);

   @Maps(
      withIgnoreFields = {"payload", "event"}
   )
   public abstract ServerEvent asServerEventDto(ServerEventJson var1);

   @Maps(
      withIgnoreFields = {"payload", "event", "eventType"}
   )
   public abstract ClientEventJson toClientEventJson(ClientEvent var1);
   @Maps(
           withIgnoreFields = {"afterActionsFunction"}
   )
   public abstract BlobStoreEvent asBlobStoreEventDto(BlobStoreEventJson var1);

   public abstract BlobStoreEventJson toBlobStoreEventJson(BlobStoreEvent var1);

   public abstract BlobDeleteEvent asBlobDeleteEventDto(BlobDeleteEventJson var1);

   public abstract BlobDeleteEventJson toBlobDeleteEventJson(BlobDeleteEvent var1);

   public abstract BlobDeleteVersionEvent asBlobDeleteVersionEventDto(BlobDeleteVersionEventJson var1);

   public abstract BlobDeleteVersionEventJson toBlobDeleteVersionEventJson(BlobDeleteVersionEvent var1);

   public abstract SaveConfigurationEvent asSaveConfigurationEventDto(SaveConfigurationEventJson var1);

   public abstract SaveConfigurationEventJson toSaveConfigurationEventJson(SaveConfigurationEvent var1);

   @Maps(withIgnoreFields = "afterActionsFunction")
   public abstract PipelinePreviewEvent asPipelinePreviewEventDto(PipelinePreviewEventJson var1);

   @Maps(withIgnoreFields = "afterActionsFunction")
   public abstract PipelinePreviewEventJson toPipelinePreviewEventJson(PipelinePreviewEvent var1);

   public abstract PipelineStopEvent asPipelineStopEventDto(PipelineStopEventJson var1);

   public abstract PipelineStopEventJson toPipelineStopEventJson(PipelineStopEvent var1);

   public abstract PipelineDeleteEvent asPipelineDeleteEventDto(PipelineDeleteEventJson var1);

   public abstract PipelineDeleteEventJson toPipelineDeleteEventJson(PipelineDeleteEvent var1);

   public abstract PipelineHistoryDeleteEvent asPipelineHistoryDeleteEventDto(PipelineHistoryDeleteEventJson var1);

   public abstract PipelineHistoryDeleteEventJson toPipelineHistoryDeleteEventJson(PipelineHistoryDeleteEvent var1);

   public abstract PipelineValidateEvent asPipelineValidateEventDto(PipelineValidateEventJson var1);

   public abstract PipelineValidateEventJson toPipelineValidateEventJson(PipelineValidateEvent var1);

   public abstract PipelineResetEvent asPipelineResetEventDto(PipelineResetEventJson var1);

   public abstract PipelineResetEventJson toPipelineResetEventJson(PipelineResetEvent var1);
}
