package com.streamsets.pipeline.lib.parser.net.netflow.v5;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.parser.net.netflow.BaseNetflowMessage;
import java.util.HashMap;
import java.util.Map;

public class NetflowV5Message extends BaseNetflowMessage {
   public static final String FIELD_VERSION = "version";
   public static final String FIELD_PACKETID = "packetid";
   public static final String FIELD_COUNT = "count";
   public static final String FIELD_SECONDS = "seconds";
   public static final String FIELD_NANOS = "nanos";
   public static final String FIELD_ID = "id";
   public static final String FIELD_SENDER = "sender";
   public static final String FIELD_LENGTH = "length";
   public static final String FIELD_UPTIME = "uptime";
   public static final String FIELD_TIMESTAMP = "timestamp";
   public static final String FIELD_SRCPORT = "srcport";
   public static final String FIELD_DSTPORT = "dstport";
   public static final String FIELD_SRCAS = "srcas";
   public static final String FIELD_DSTAS = "dstas";
   public static final String FIELD_PACKETS = "dPkts";
   public static final String FIELD_DOCTECTS = "dOctets";
   public static final String FIELD_PROTO = "proto";
   public static final String FIELD_TOS = "tos";
   public static final String FIELD_TCPFLAGS = "tcp_flags";
   public static final String FIELD_FIRST = "first";
   public static final String FIELD_RAW_FIRST = "raw_first";
   public static final String FIELD_LAST = "last";
   public static final String FIELD_RAW_LAST = "raw_last";
   public static final String FIELD_SRCADDR = "srcaddr";
   public static final String FIELD_DSTADDR = "dstaddr";
   public static final String FIELD_NEXTHOP = "nexthop";
   public static final String FIELD_SRCADDR_S = "srcaddr_s";
   public static final String FIELD_DSTADDR_S = "dstaddr_s";
   public static final String FIELD_NEXTHOP_S = "nexthop_s";
   public static final String FIELD_SNMPINPUT = "snmpinput";
   public static final String FIELD_SNMPOUTPUT = "snmponput";
   public static final String FIELD_SRCMASK = "src_mask";
   public static final String FIELD_DSTMASK = "dst_mask";
   public static final String FIELD_READERID = "readerId";
   public static final String FIELD_FLOWSEQ = "flowseq";
   public static final String FIELD_ENGINETYPE = "enginetype";
   public static final String FIELD_ENGINEID = "engineid";
   public static final String FIELD_RAW_SAMPLING = "raw_sampling";
   public static final String FIELD_SAMPLINGINT = "samplingint";
   public static final String FIELD_SAMPLINGMODE = "samplingmode";
   private String packetId;
   private int count;
   private String id;
   private String sender;
   private int length;
   private long uptime;
   private long timestamp;
   private int srcPort;
   private int dstPort;
   private int srcAs;
   private int dstAs;
   private long dPkts;
   private long dOctets;
   private short proto;
   private short tos;
   private short tcpFlags;
   private long first;
   private long last;
   private int srcAddr;
   private int dstAddr;
   private int nextHop;
   private String srcAddrString;
   private String dstAddrString;
   private String nexthopString;
   private int snmpInput;
   private int snmpOnput;
   private short srcMask;
   private short dstMask;
   private String readerId;
   private long flowSequence;
   private short engineType;
   private short engineId;
   private int rawSampling;
   private int samplingInterval;
   private int samplingMode;
   private long seconds;
   private long nanos;
   private long rawFirst;
   private long rawLast;

   public int getNetflowVersion() {
      return 5;
   }

   public String getPacketId() {
      return this.packetId;
   }

   public void setPacketId(String packetId) {
      this.packetId = packetId;
   }

   public int getCount() {
      return this.count;
   }

   public void setCount(int count) {
      this.count = count;
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getSender() {
      return this.sender;
   }

   public void setSender(String sender) {
      this.sender = sender;
   }

   public int getLength() {
      return this.length;
   }

   public void setLength(int length) {
      this.length = length;
   }

   public long getUptime() {
      return this.uptime;
   }

   public void setUptime(long uptime) {
      this.uptime = uptime;
   }

   public long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(long timestamp) {
      this.timestamp = timestamp;
   }

   public int getSrcPort() {
      return this.srcPort;
   }

   public void setSrcPort(int srcPort) {
      this.srcPort = srcPort;
   }

   public int getDstPort() {
      return this.dstPort;
   }

   public void setDstPort(int dstPort) {
      this.dstPort = dstPort;
   }

   public int getSrcAs() {
      return this.srcAs;
   }

   public void setSrcAs(int srcAs) {
      this.srcAs = srcAs;
   }

   public int getDstAs() {
      return this.dstAs;
   }

   public void setDstAs(int dstAs) {
      this.dstAs = dstAs;
   }

   public long getdPkts() {
      return this.dPkts;
   }

   public void setdPkts(long dPkts) {
      this.dPkts = dPkts;
   }

   public long getdOctets() {
      return this.dOctets;
   }

   public void setdOctets(long dOctets) {
      this.dOctets = dOctets;
   }

   public short getProto() {
      return this.proto;
   }

   public void setProto(short proto) {
      this.proto = proto;
   }

   public short getTos() {
      return this.tos;
   }

   public void setTos(short tos) {
      this.tos = tos;
   }

   public short getTcpFlags() {
      return this.tcpFlags;
   }

   public void setTcpFlags(short tcpFlags) {
      this.tcpFlags = tcpFlags;
   }

   public long getFirst() {
      return this.first;
   }

   public void setFirst(long first) {
      this.first = first;
   }

   public long getLast() {
      return this.last;
   }

   public void setLast(long last) {
      this.last = last;
   }

   public int getSrcAddr() {
      return this.srcAddr;
   }

   public void setSrcAddr(int srcAddr) {
      this.srcAddr = srcAddr;
   }

   public int getDstAddr() {
      return this.dstAddr;
   }

   public void setDstAddr(int dstAddr) {
      this.dstAddr = dstAddr;
   }

   public int getNextHop() {
      return this.nextHop;
   }

   public void setNextHop(int nextHop) {
      this.nextHop = nextHop;
   }

   public String getSrcAddrString() {
      return this.srcAddrString;
   }

   public void setSrcAddrString(String srcAddrString) {
      this.srcAddrString = srcAddrString;
   }

   public String getDstAddrString() {
      return this.dstAddrString;
   }

   public void setDstAddrString(String dstAddrString) {
      this.dstAddrString = dstAddrString;
   }

   public String getNexthopString() {
      return this.nexthopString;
   }

   public void setNexthopString(String nexthopString) {
      this.nexthopString = nexthopString;
   }

   public int getSnmpInput() {
      return this.snmpInput;
   }

   public void setSnmpInput(int snmpInput) {
      this.snmpInput = snmpInput;
   }

   public int getSnmpOnput() {
      return this.snmpOnput;
   }

   public void setSnmpOnput(int snmpOnput) {
      this.snmpOnput = snmpOnput;
   }

   public short getSrcMask() {
      return this.srcMask;
   }

   public void setSrcMask(short srcMask) {
      this.srcMask = srcMask;
   }

   public short getDstMask() {
      return this.dstMask;
   }

   public void setDstMask(short dstMask) {
      this.dstMask = dstMask;
   }

   public String getReaderId() {
      return this.readerId;
   }

   public void setReaderId(String readerId) {
      this.readerId = readerId;
   }

   public long getFlowSequence() {
      return this.flowSequence;
   }

   public void setFlowSequence(long flowSequence) {
      this.flowSequence = flowSequence;
   }

   public short getEngineType() {
      return this.engineType;
   }

   public void setEngineType(short engineType) {
      this.engineType = engineType;
   }

   public short getEngineId() {
      return this.engineId;
   }

   public void setEngineId(short engineId) {
      this.engineId = engineId;
   }

   public int getRawSampling() {
      return this.rawSampling;
   }

   public void setRawSampling(int rawSampling) {
      this.rawSampling = rawSampling;
   }

   public int getSamplingInterval() {
      return this.samplingInterval;
   }

   public void setSamplingInterval(int samplingInterval) {
      this.samplingInterval = samplingInterval;
   }

   public int getSamplingMode() {
      return this.samplingMode;
   }

   public void setSamplingMode(int samplingMode) {
      this.samplingMode = samplingMode;
   }

   public long getSeconds() {
      return this.seconds;
   }

   public void setSeconds(long seconds) {
      this.seconds = seconds;
   }

   public long getNanos() {
      return this.nanos;
   }

   public void setNanos(long nanos) {
      this.nanos = nanos;
   }

   public long getRawFirst() {
      return this.rawFirst;
   }

   public void setRawFirst(long rawFirst) {
      this.rawFirst = rawFirst;
   }

   public long getRawLast() {
      return this.rawLast;
   }

   public void setRawLast(long rawLast) {
      this.rawLast = rawLast;
   }

   public void populateRecord(Record record) {
      Map fields = new HashMap();
      fields.put("version", Field.create(this.getNetflowVersion()));
      fields.put("packetid", Field.create(this.getPacketId()));
      fields.put("sender", Field.create(this.getSender()));
      fields.put("length", Field.create(this.getLength()));
      fields.put("uptime", Field.create(this.getUptime()));
      fields.put("seconds", Field.create(this.getSeconds()));
      fields.put("nanos", Field.create(this.getNanos()));
      fields.put("timestamp", Field.create(this.getTimestamp()));
      fields.put("flowseq", Field.create(this.getFlowSequence()));
      fields.put("engineid", Field.create(this.getEngineId()));
      fields.put("enginetype", Field.create(this.getEngineType()));
      fields.put("raw_sampling", Field.create(this.getRawSampling()));
      fields.put("samplingint", Field.create(this.getSamplingInterval()));
      fields.put("samplingmode", Field.create(this.getSamplingMode()));
      fields.put("readerId", Field.create(this.getReaderId()));
      fields.put("count", Field.create(this.getCount()));
      fields.put("id", Field.create(this.getId()));
      fields.put("srcaddr", Field.create(this.getSrcAddr()));
      fields.put("dstaddr", Field.create(this.getDstAddr()));
      fields.put("nexthop", Field.create(this.getNextHop()));
      fields.put("srcaddr_s", Field.create(this.getSrcAddrString()));
      fields.put("dstaddr_s", Field.create(this.getDstAddrString()));
      fields.put("nexthop_s", Field.create(this.getNexthopString()));
      fields.put("srcport", Field.create(this.getSrcPort()));
      fields.put("dstport", Field.create(this.getDstPort()));
      fields.put("srcas", Field.create(this.getSrcAs()));
      fields.put("dstas", Field.create(this.getDstAs()));
      fields.put("dPkts", Field.create(this.getdPkts()));
      fields.put("dOctets", Field.create(this.getdOctets()));
      fields.put("proto", Field.create(this.getProto()));
      fields.put("tos", Field.create(this.getTos()));
      fields.put("tcp_flags", Field.create(this.getTcpFlags()));
      fields.put("first", Field.create(this.getFirst()));
      fields.put("raw_first", Field.create(this.getRawFirst()));
      fields.put("last", Field.create(this.getLast()));
      fields.put("raw_last", Field.create(this.getRawLast()));
      fields.put("snmpinput", Field.create(this.getSnmpInput()));
      fields.put("snmponput", Field.create(this.getSnmpOnput()));
      fields.put("src_mask", Field.create(this.getSrcMask()));
      fields.put("dst_mask", Field.create(this.getDstMask()));
      record.set(Field.create(fields));
   }
}
