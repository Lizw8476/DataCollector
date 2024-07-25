package com.streamsets.pipeline.lib.parser.net.netflow.v9;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.parser.net.netflow.BaseNetflowMessage;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesMode;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public class NetflowV9Message extends BaseNetflowMessage {
   public static final String FIELD_VERSION = "version";
   public static final String FIELD_FLOW_RECORD_COUNT = "flowRecordCount";
   public static final String FIELD_SYS_UPTIME_MS = "sysUptimeMs";
   public static final String FIELD_UNIX_SECONDS = "unixSeconds";
   public static final String FIELD_SEQUENCE_NUMBER = "sequenceNumber";
   public static final String FIELD_SOURCE_ID = "sourceId";
   public static final String FIELD_SOURCE_ID_RAW = "sourceIdRaw";
   public static final String FIELD_FLOW_KIND = "flowKind";
   public static final String FIELD_PACKET_HEADER = "packetHeader";
   public static final String FIELD_RAW_VALUES = "rawValues";
   public static final String FIELD_INTERPRETED_VALUES = "values";
   public static final String FIELD_FLOW_TEMPLATE_ID = "flowTemplateId";
   public static final String FIELD_SENDER = "sender";
   public static final String FIELD_RECIPIENT = "recipient";
   private OutputValuesMode outputValuesMode;
   private int flowRecordCount = 0;
   private long systemUptimeMs = 0L;
   private long unixSeconds = 0L;
   private long sequenceNumber = 0L;
   private byte[] sourceIdBytes;
   private long sourceId = 0L;
   private FlowKind flowKind;
   private InetSocketAddress sender;
   private InetSocketAddress recipient;
   private final List fields = new ArrayList();
   private int flowTemplateId;

   public int getFlowRecordCount() {
      return this.flowRecordCount;
   }

   public void setFlowRecordCount(int flowRecordCount) {
      this.flowRecordCount = flowRecordCount;
   }

   public long getSystemUptimeMs() {
      return this.systemUptimeMs;
   }

   public void setSystemUptimeMs(long systemUptimeMs) {
      this.systemUptimeMs = systemUptimeMs;
   }

   public long getUnixSeconds() {
      return this.unixSeconds;
   }

   public void setUnixSeconds(long unixSeconds) {
      this.unixSeconds = unixSeconds;
   }

   public long getSequenceNumber() {
      return this.sequenceNumber;
   }

   public void setSequenceNumber(long sequenceNumber) {
      this.sequenceNumber = sequenceNumber;
   }

   public byte[] getSourceIdBytes() {
      return this.sourceIdBytes;
   }

   public void setSourceIdBytes(byte[] sourceIdBytes) {
      this.sourceIdBytes = sourceIdBytes;
   }

   public long getSourceId() {
      return this.sourceId;
   }

   public void setSourceId(long sourceId) {
      this.sourceId = sourceId;
   }

   public OutputValuesMode getOutputValuesMode() {
      return this.outputValuesMode;
   }

   public void setOutputValuesMode(OutputValuesMode outputValuesMode) {
      this.outputValuesMode = outputValuesMode;
   }

   public FlowKind getFlowKind() {
      return this.flowKind;
   }

   public void setFlowKind(FlowKind flowKind) {
      this.flowKind = flowKind;
   }

   public InetSocketAddress getSender() {
      return this.sender;
   }

   public void setSender(InetSocketAddress sender) {
      this.sender = sender;
   }

   public InetSocketAddress getRecipient() {
      return this.recipient;
   }

   public void setRecipient(InetSocketAddress recipient) {
      this.recipient = recipient;
   }

   public void populateRecord(Record record) {
      LinkedHashMap rootMap = new LinkedHashMap();
      rootMap.put("flowKind", Field.create(this.getFlowKind().name()));
      if (this.getSender() != null) {
         rootMap.put("sender", Field.create(this.getSender().toString()));
      }

      if (this.getRecipient() != null) {
         rootMap.put("recipient", Field.create(this.getRecipient().toString()));
      }

      LinkedHashMap headerFields = new LinkedHashMap();
      headerFields.put("version", Field.create(this.getNetflowVersion()));
      headerFields.put("flowRecordCount", Field.create(this.getFlowRecordCount()));
      headerFields.put("sysUptimeMs", Field.create(this.getSystemUptimeMs()));
      headerFields.put("unixSeconds", Field.create(this.getUnixSeconds()));
      headerFields.put("sequenceNumber", Field.create(this.getSequenceNumber()));
      headerFields.put("sourceId", Field.create(this.getSourceId()));
      headerFields.put("sourceIdRaw", Field.create(this.getSourceIdBytes()));
      rootMap.put("packetHeader", Field.createListMap(headerFields));
      rootMap.put("flowTemplateId", Field.create(this.getFlowTemplateId()));
      switch (this.outputValuesMode) {
         case RAW_AND_INTERPRETED:
            rootMap.put("rawValues", Field.createListMap(this.createFieldsMap(true)));
            rootMap.put("values", Field.createListMap(this.createFieldsMap(false)));
            break;
         case RAW_ONLY:
            rootMap.put("rawValues", Field.createListMap(this.createFieldsMap(true)));
            break;
         case INTERPRETED_ONLY:
            rootMap.put("values", Field.createListMap(this.createFieldsMap(false)));
      }

      record.set(Field.createListMap(rootMap));
   }

   public LinkedHashMap createFieldsMap(boolean rawValues) {
      LinkedHashMap fields = new LinkedHashMap();
      this.getFields().forEach((field) -> {
         fields.put(field.getSdcFieldName(), rawValues ? Field.create(field.getRawValue()) : field.getInterpretedValueField());
      });
      return fields;
   }

   public List<NetflowV9Field> getFields() {
      return this.fields;
   }

   public void setFields(List fields) {
      if (fields != null) {
         this.fields.addAll(fields);
      }

   }

   public int getFlowTemplateId() {
      return this.flowTemplateId;
   }

   public void setFlowTemplateId(int flowTemplateId) {
      this.flowTemplateId = flowTemplateId;
   }

   public int getNetflowVersion() {
      return 9;
   }
}
