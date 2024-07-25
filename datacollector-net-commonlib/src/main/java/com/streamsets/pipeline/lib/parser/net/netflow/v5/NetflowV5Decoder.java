package com.streamsets.pipeline.lib.parser.net.netflow.v5;

import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.net.netflow.Errors;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowCommonDecoder;
import com.streamsets.pipeline.lib.parser.net.netflow.UUIDs;
import com.streamsets.pipeline.lib.parser.net.netflow.VersionSpecificNetflowDecoder;
import io.netty.buffer.ByteBuf;
import java.net.InetSocketAddress;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

public class NetflowV5Decoder implements VersionSpecificNetflowDecoder {
   private static final int V5_HEADER_SIZE = 24;
   private static final int V5_FLOW_SIZE = 48;
   private final NetflowCommonDecoder parentDecoder;
   private boolean readHeader = false;
   private int count = 0;
   private long uptime = 0L;
   private long seconds = 0L;
   private long nanos = 0L;
   private long millis = 0L;
   private long timestamp = 0L;
   private long flowSequence = 0L;
   private short engineType = 0;
   private short engineId = 0;
   private int sampling = 0;
   private int samplingInterval = 0;
   private int samplingMode = 0;
   private UUID packetId = null;
   private String readerId = null;
   private int readIndex = 0;
   private List result = new LinkedList();

   public NetflowV5Decoder(NetflowCommonDecoder parentDecoder) {
      this.parentDecoder = parentDecoder;
   }

   public List parse(int netflowVersion, int packetLength, boolean packetLengthCheck, ByteBuf buf, InetSocketAddress sender, InetSocketAddress recipient) throws OnRecordErrorException {
      if (!this.readHeader) {
         this.count = buf.readUnsignedShort();
         if (this.count <= 0) {
            throw new OnRecordErrorException(Errors.NETFLOW_01, new Object[]{Utils.format("Count is invalid: {}", new Object[]{this.count})});
         }

         if (packetLengthCheck && packetLength < 24 + this.count * 48) {
            String msg = Utils.format("Readable bytes {} too small for count {} (max {})", new Object[]{packetLength, this.count, 24 + this.count * 48});
            throw new OnRecordErrorException(Errors.NETFLOW_01, new Object[]{msg});
         }

         this.readerId = String.valueOf(recipient);
         this.uptime = buf.readUnsignedInt();
         this.seconds = buf.readUnsignedInt();
         this.nanos = buf.readUnsignedInt();
         this.millis = this.nanos / 1000000L;
         this.timestamp = this.seconds * 1000L + this.millis;
         this.packetId = UUIDs.startOfJavaTimestamp(this.timestamp);
         this.flowSequence = buf.readUnsignedInt();
         this.engineType = buf.readUnsignedByte();
         this.engineId = buf.readUnsignedByte();
         this.sampling = buf.readUnsignedShort();
         this.samplingInterval = this.sampling & 16383;
         this.samplingMode = this.sampling >> 14;
         this.readHeader = true;
         this.parentDecoder.doCheckpoint();
      }

      while(this.readIndex < this.count) {
         NetflowV5Message msg = new NetflowV5Message();
         msg.setSeconds(this.seconds);
         msg.setNanos(this.nanos);
         msg.setCount(this.count);
         int srcaddr = (int)buf.readUnsignedInt();
         int dstaddr = (int)buf.readUnsignedInt();
         int nexthop = (int)buf.readUnsignedInt();
         msg.setSnmpInput(buf.readUnsignedShort());
         msg.setSnmpOnput(buf.readUnsignedShort());
         msg.setPacketId(this.packetId.toString());
         msg.setSender(sender == null ? "unknown" : sender.getAddress().toString());
         msg.setLength(packetLength);
         msg.setUptime(this.uptime);
         msg.setTimestamp(this.timestamp);
         msg.setFlowSequence(this.flowSequence);
         msg.setEngineId(this.engineId);
         msg.setEngineType(this.engineType);
         msg.setRawSampling(this.sampling);
         msg.setSamplingInterval(this.samplingInterval);
         msg.setSamplingMode(this.samplingMode);
         msg.setReaderId(this.readerId);
         long packets = buf.readUnsignedInt();
         long octets = buf.readUnsignedInt();
         long first = buf.readUnsignedInt();
         msg.setRawFirst(first);
         if (first > 0L) {
            msg.setFirst(this.timestamp - this.uptime + first);
         } else {
            msg.setFirst(0L);
         }

         long last = buf.readUnsignedInt();
         msg.setRawLast(last);
         if (last > 0L) {
            msg.setLast(this.timestamp - this.uptime + last);
         } else {
            msg.setLast(0L);
         }

         msg.setId(UUIDs.timeBased().toString());
         msg.setSrcAddr(srcaddr);
         msg.setDstAddr(dstaddr);
         msg.setNextHop(nexthop);
         msg.setSrcAddrString(NetflowCommonDecoder.ipV4ToString(srcaddr));
         msg.setDstAddrString(NetflowCommonDecoder.ipV4ToString(dstaddr));
         msg.setNexthopString(NetflowCommonDecoder.ipV4ToString(nexthop));
         msg.setSrcPort(buf.readUnsignedShort());
         msg.setDstPort(buf.readUnsignedShort());
         buf.readByte();
         msg.setTcpFlags(buf.readUnsignedByte());
         msg.setProto(buf.readUnsignedByte());
         msg.setTos(buf.readUnsignedByte());
         msg.setSrcAs(buf.readUnsignedShort());
         msg.setDstAs(buf.readUnsignedShort());
         msg.setSrcMask(buf.readUnsignedByte());
         msg.setDstMask(buf.readUnsignedByte());
         msg.setdPkts(packets);
         msg.setdOctets(octets);
         buf.skipBytes(2);
         this.result.add(msg);
         ++this.readIndex;
         this.parentDecoder.doCheckpoint();
      }

      LinkedList returnResults = new LinkedList(this.result);
      this.resetState();
      return returnResults;
   }

   public void resetState() {
      this.readHeader = false;
      this.count = 0;
      this.uptime = 0L;
      this.seconds = 0L;
      this.nanos = 0L;
      this.millis = 0L;
      this.timestamp = 0L;
      this.flowSequence = 0L;
      this.engineType = 0;
      this.engineId = 0;
      this.sampling = 0;
      this.samplingInterval = 0;
      this.samplingMode = 0;
      this.packetId = null;
      this.readerId = null;
      this.readIndex = 0;
      this.result.clear();
   }
}
