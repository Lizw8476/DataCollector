package com.streamsets.pipeline.lib.parser.net.syslog;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.parser.net.MessageToRecord;
import java.util.HashMap;
import java.util.Map;

public class SyslogMessage implements MessageToRecord {
   public static final String FIELD_SYSLOG_FACILITY = "facility";
   public static final String FIELD_SYSLOG_SEVERITY = "severity";
   public static final String FIELD_SYSLOG_PRIORITY = "priority";
   public static final String FIELD_SYSLOG_VERSION = "version";
   public static final String FIELD_TIMESTAMP = "timestamp";
   public static final String FIELD_HOST = "host";
   public static final String FIELD_REMAINING = "remaining";
   public static final String FIELD_RAW = "raw";
   public static final String FIELD_RECEIVER_PORT = "receiverPort";
   public static final String FIELD_RECEIVER_ADDR = "receiverAddr";
   public static final String FIELD_SENDER_PORT = "senderPort";
   public static final String FIELD_SENDER_ADDR = "senderAddr";
   private String senderHost;
   private String senderAddress;
   private int senderPort;
   private String receiverHost;
   private String receiverAddress;
   private int receiverPort;
   private String rawMessage;
   private int priority;
   private int facility;
   private int severity;
   private int syslogVersion;
   private long timestamp;
   private String host;
   private String remainingMessage;

   public String getSenderHost() {
      return this.senderHost;
   }

   public void setSenderHost(String senderHost) {
      this.senderHost = senderHost;
   }

   public String getSenderAddress() {
      return this.senderAddress;
   }

   public void setSenderAddress(String senderAddress) {
      this.senderAddress = senderAddress;
   }

   public int getSenderPort() {
      return this.senderPort;
   }

   public void setSenderPort(int senderPort) {
      this.senderPort = senderPort;
   }

   public String getReceiverHost() {
      return this.receiverHost;
   }

   public void setReceiverHost(String receiverHost) {
      this.receiverHost = receiverHost;
   }

   public String getReceiverAddress() {
      return this.receiverAddress;
   }

   public void setReceiverAddress(String receiverAddress) {
      this.receiverAddress = receiverAddress;
   }

   public int getReceiverPort() {
      return this.receiverPort;
   }

   public void setReceiverPort(int receiverPort) {
      this.receiverPort = receiverPort;
   }

   public String getRawMessage() {
      return this.rawMessage;
   }

   public void setRawMessage(String rawMessage) {
      this.rawMessage = rawMessage;
   }

   public int getPriority() {
      return this.priority;
   }

   public void setPriority(int priority) {
      this.priority = priority;
   }

   public int getFacility() {
      return this.facility;
   }

   public void setFacility(int facility) {
      this.facility = facility;
   }

   public int getSeverity() {
      return this.severity;
   }

   public void setSeverity(int severity) {
      this.severity = severity;
   }

   public int getSyslogVersion() {
      return this.syslogVersion;
   }

   public void setSyslogVersion(int syslogVersion) {
      this.syslogVersion = syslogVersion;
   }

   public long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(long timestamp) {
      this.timestamp = timestamp;
   }

   public String getHost() {
      return this.host;
   }

   public void setHost(String host) {
      this.host = host;
   }

   public String getRemainingMessage() {
      return this.remainingMessage;
   }

   public void setRemainingMessage(String remainingMessage) {
      this.remainingMessage = remainingMessage;
   }

   public void populateRecord(Record record) {
      Map fields = new HashMap();
      fields.put("senderAddr", Field.create(this.getSenderAddress()));
      fields.put("senderPort", Field.create(this.getSenderPort()));
      fields.put("raw", Field.create(this.getRawMessage()));
      fields.put("priority", Field.create(this.getPriority()));
      fields.put("facility", Field.create(this.getFacility()));
      fields.put("severity", Field.create(this.getSeverity()));
      fields.put("version", Field.create(this.getSyslogVersion()));
      fields.put("timestamp", Field.create(this.getTimestamp()));
      fields.put("host", Field.create(this.getHost()));
      fields.put("remaining", Field.create(this.getRemainingMessage()));
      fields.put("receiverAddr", Field.create(this.getReceiverAddress()));
      fields.put("receiverPort", Field.create(this.getReceiverPort()));
      record.set(Field.create(fields));
   }
}
