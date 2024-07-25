package com.streamsets.pipeline.lib.parser.net.netflow.v9;

import com.google.common.base.Charsets;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.primitives.Ints;
import com.google.common.primitives.Shorts;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.net.netflow.Errors;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowCommonDecoder;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesMode;
import com.streamsets.pipeline.lib.parser.net.netflow.VersionSpecificNetflowDecoder;
import io.netty.buffer.ByteBuf;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NetflowV9Decoder implements VersionSpecificNetflowDecoder {
   private static final Logger LOG = LoggerFactory.getLogger(NetflowV9Decoder.class);
   private static final int V9_HEADER_SIZE = 20;
   private final NetflowCommonDecoder parentDecoder;
   private final OutputValuesMode outputValuesMode;
   private boolean readHeader;
   private Integer count;
   private Long sysUptimeMs;
   private Long unixSeconds;
   private Long packetSequenceNum;
   private byte[] sourceIdBytes;
   private long sourceId;
   private long timestamp;
   private short engineType;
   private short engineId;
   private int sampling;
   private int samplingInterval;
   private int samplingMode;
   private UUID packetId;
   private String readerId;
   private int readIndex;
   private Integer currentFlowsetId;
   private List currentTemplateFields;
   private Integer currentTemplateFieldCount;
   private int currentTemplateFieldInd;
   private Integer currentTemplateLength;
   private int currentTemplateBytesToRead;
   private Integer currentTemplateId;
   private Integer currentFieldType;
   private Integer currentFieldLength;
   private Integer currentDataFlowLength;
   private Integer currentDataFlowBytesToRead;
   private int currentDataFlowFieldInd;
   private List currentDataFlowFields;
   private List currentOptionsTemplateFields;
   private Integer optionsTemplateScopeLength;
   private Integer optionsTemplateFieldsLength;
   private byte[] currentRawBytes;
   private Integer currentRawBytesIndex;
   private final List result;
   private final Cache flowSetTemplateCache;

   public NetflowV9Decoder(NetflowCommonDecoder parentDecoder, OutputValuesMode outputValuesMode, int maxTemplateCacheSize, int templateCacheTimeoutMs) {
      this(parentDecoder, outputValuesMode, () -> {
         return buildTemplateCache(maxTemplateCacheSize, templateCacheTimeoutMs);
      });
   }

   public NetflowV9Decoder(NetflowCommonDecoder parentDecoder, OutputValuesMode outputValuesMode, NetflowV9TemplateCacheProvider templateCacheProvider) {
      this.readHeader = false;
      this.count = null;
      this.sysUptimeMs = null;
      this.unixSeconds = null;
      this.packetSequenceNum = null;
      this.sourceIdBytes = null;
      this.sourceId = 0L;
      this.timestamp = 0L;
      this.engineType = 0;
      this.engineId = 0;
      this.sampling = 0;
      this.samplingInterval = 0;
      this.samplingMode = 0;
      this.packetId = null;
      this.readerId = null;
      this.readIndex = 0;
      this.currentFlowsetId = null;
      this.currentTemplateFields = null;
      this.currentTemplateFieldCount = null;
      this.currentTemplateFieldInd = -1;
      this.currentTemplateLength = null;
      this.currentTemplateBytesToRead = -1;
      this.currentTemplateId = null;
      this.currentFieldType = null;
      this.currentFieldLength = null;
      this.currentDataFlowLength = null;
      this.currentDataFlowBytesToRead = null;
      this.currentDataFlowFieldInd = -1;
      this.currentDataFlowFields = null;
      this.currentOptionsTemplateFields = null;
      this.optionsTemplateScopeLength = null;
      this.optionsTemplateFieldsLength = null;
      this.currentRawBytes = null;
      this.currentRawBytesIndex = null;
      this.result = new LinkedList();
      this.parentDecoder = parentDecoder;
      this.outputValuesMode = outputValuesMode;
      this.flowSetTemplateCache = templateCacheProvider.getFlowSetTemplateCache();
   }

   public static Cache buildTemplateCache(int maxTemplateCacheSize, int templateCacheTimeoutMs) {
      CacheBuilder cacheBuilder = CacheBuilder.newBuilder();
      if (maxTemplateCacheSize > 0) {
         cacheBuilder = cacheBuilder.maximumSize((long)maxTemplateCacheSize);
      }

      if (templateCacheTimeoutMs > 0) {
         cacheBuilder = cacheBuilder.expireAfterAccess((long)templateCacheTimeoutMs, TimeUnit.MILLISECONDS);
      }

      if (LOG.isTraceEnabled()) {
         cacheBuilder = cacheBuilder.removalListener((notification) -> {
            LOG.trace("Removing flow set template entry {} for cause: {} ", notification.getKey(), notification.getCause());
         });
      }

      return cacheBuilder.build();
   }

   public List parse(int netflowVersion, int packetLength, boolean packetLengthCheck, ByteBuf buf, InetSocketAddress sender, InetSocketAddress recipient) throws OnRecordErrorException {
      if (!this.readHeader) {
         if (this.count == null) {
            this.count = this.readUnsignedShortAndCheckpoint(buf);
         }

         if (this.count <= 0) {
            throw new OnRecordErrorException(Errors.NETFLOW_01, new Object[]{Utils.format("Count is invalid: {}", new Object[]{this.count})});
         }

         if (this.sysUptimeMs == null) {
            this.sysUptimeMs = this.readUnsignedIntAndCheckpoint(buf);
         }

         if (this.unixSeconds == null) {
            this.unixSeconds = this.readUnsignedIntAndCheckpoint(buf);
         }

         if (this.packetSequenceNum == null) {
            this.packetSequenceNum = this.readUnsignedIntAndCheckpoint(buf);
         }

         if (this.sourceIdBytes == null) {
            this.sourceIdBytes = this.readBytesAndCheckpoint(buf, 4);
            this.sourceId = (long)Ints.fromByteArray(this.sourceIdBytes);
         }

         this.readHeader = true;
         this.parentDecoder.doCheckpoint();
      }

      while(this.readIndex < this.count) {
         if (this.currentFlowsetId == null) {
            this.currentFlowsetId = this.readUnsignedShortAndCheckpoint(buf);
         }

         if (this.currentFlowsetId < 255) {
            if (this.currentTemplateLength == null) {
               this.currentTemplateLength = this.readUnsignedShortAndCheckpoint(buf);
               this.currentTemplateBytesToRead = this.currentTemplateLength - 4;
            }

            while(true) {
               while(this.currentTemplateBytesToRead > 0) {
                  if (this.currentTemplateId == null) {
                     this.currentTemplateId = this.readUnsignedShortAndCheckpoint(buf);
                     this.currentTemplateBytesToRead -= 2;
                  }

                  switch (this.currentFlowsetId) {
                     case 0:
                        if (this.currentTemplateFieldCount == null) {
                           this.currentTemplateFieldCount = this.readUnsignedShortAndCheckpoint(buf);
                           this.currentTemplateBytesToRead -= 2;
                           this.currentTemplateFields = new LinkedList();
                           this.currentTemplateFieldInd = 0;
                        }
                        break;
                     case 1:
                        if (this.optionsTemplateScopeLength == null) {
                           this.optionsTemplateScopeLength = this.readUnsignedShortAndCheckpoint(buf);
                           this.currentOptionsTemplateFields = new LinkedList();
                           this.currentTemplateBytesToRead -= 2;
                        }

                        if (this.optionsTemplateFieldsLength == null) {
                           this.optionsTemplateFieldsLength = this.readUnsignedShortAndCheckpoint(buf);
                           this.currentTemplateBytesToRead -= 2;
                        }

                        while(this.currentTemplateBytesToRead > 0) {
                           boolean finishedScopeFields = this.optionsTemplateScopeLength <= 0;
                           if (this.currentFieldType == null) {
                              this.currentFieldType = this.readUnsignedShortAndCheckpoint(buf);
                              this.currentTemplateBytesToRead -= 2;
                           }

                           if (this.currentFieldLength == null) {
                              this.currentFieldLength = this.readUnsignedShortAndCheckpoint(buf);
                              this.currentTemplateBytesToRead -= 2;
                           }

                           NetflowV9FieldTemplate optionsFieldTemplate;
                           if (finishedScopeFields) {
                              optionsFieldTemplate = new NetflowV9FieldTemplate(this.currentFieldType, this.currentFieldLength);
                              this.optionsTemplateFieldsLength = this.optionsTemplateFieldsLength - 4;
                           } else {
                              optionsFieldTemplate = NetflowV9FieldTemplate.getScopeFieldTemplate(this.currentFieldType, this.currentFieldLength);
                              this.optionsTemplateScopeLength = this.optionsTemplateScopeLength - 4;
                           }

                           this.currentOptionsTemplateFields.add(optionsFieldTemplate);
                           this.currentFieldType = null;
                           this.currentFieldLength = null;
                        }

                        FlowSetTemplate optionsTemplate = new FlowSetTemplate(FlowKind.OPTIONS, this.currentTemplateId, this.currentTemplateFields);
                        this.flowSetTemplateCache.put(new FlowSetTemplateCacheKey(FlowKind.OPTIONS, this.sourceIdBytes, sender, this.currentTemplateId), optionsTemplate);
                        this.currentOptionsTemplateFields = null;
                        this.optionsTemplateScopeLength = null;
                        this.optionsTemplateFieldsLength = null;
                        continue;
                     default:
                        throw new OnRecordErrorException(Errors.NETFLOW_10, new Object[]{this.currentFlowsetId});
                  }

                  while(this.currentTemplateFieldInd < this.currentTemplateFieldCount) {
                     if (this.currentFieldType == null) {
                        this.currentFieldType = this.readUnsignedShortAndCheckpoint(buf);
                        this.currentTemplateBytesToRead -= 2;
                     }

                     if (this.currentFieldLength == null) {
                        this.currentFieldLength = this.readUnsignedShortAndCheckpoint(buf);
                        this.currentTemplateBytesToRead -= 2;
                     }

                     NetflowV9FieldTemplate fieldTemplate = new NetflowV9FieldTemplate(this.currentFieldType, this.currentFieldLength);
                     this.currentTemplateFields.add(fieldTemplate);
                     ++this.currentTemplateFieldInd;
                     this.currentFieldType = null;
                     this.currentFieldLength = null;
                  }

                  FlowSetTemplate template = new FlowSetTemplate(FlowKind.FLOWSET, this.currentTemplateId, this.currentTemplateFields);
                  FlowSetTemplateCacheKey flowsetTemplateCacheKey = new FlowSetTemplateCacheKey(FlowKind.FLOWSET, this.sourceIdBytes, sender, this.currentTemplateId);
                  this.flowSetTemplateCache.put(flowsetTemplateCacheKey, template);
                  if (LOG.isTraceEnabled()) {
                     LOG.trace("Cached new flowset template {} with {} fields", flowsetTemplateCacheKey.toString(), this.currentTemplateFieldCount);
                  }

                  ++this.readIndex;
                  this.currentTemplateFieldCount = null;
                  this.currentTemplateFields = null;
                  this.currentTemplateFieldInd = -1;
                  this.currentTemplateId = null;
               }

               this.currentTemplateId = null;
               this.currentTemplateLength = null;
               this.currentTemplateBytesToRead = -1;
               break;
            }
         } else {
            int templateId = this.currentFlowsetId;
            FlowSetTemplate template = (FlowSetTemplate)this.flowSetTemplateCache.getIfPresent(new FlowSetTemplateCacheKey(FlowKind.FLOWSET, this.sourceIdBytes, sender, templateId));
            if (template == null) {
               throw new OnRecordErrorException(Errors.NETFLOW_11, new Object[]{this.currentFlowsetId});
            }

            if (this.currentDataFlowLength == null) {
               this.currentDataFlowLength = this.readUnsignedShortAndCheckpoint(buf);
               this.currentDataFlowBytesToRead = this.currentDataFlowLength - 4;
            }

            while(this.currentDataFlowBytesToRead > 0) {
               if (this.currentDataFlowFieldInd < 0 && this.currentDataFlowBytesToRead < template.getTotalFieldsLength()) {
                  this.readBytesAndCheckpoint(buf, this.currentDataFlowBytesToRead);
                  break;
               }

               if (this.currentDataFlowFields == null) {
                  this.currentDataFlowFields = new LinkedList();
                  this.currentDataFlowFieldInd = 0;
               }

               List fieldTemplates = template.getFieldTemplates();

               for(int numDataFlowFields = fieldTemplates.size(); this.currentDataFlowFieldInd < numDataFlowFields; ++this.currentDataFlowFieldInd) {
                  NetflowV9FieldTemplate fieldTemplate = (NetflowV9FieldTemplate)fieldTemplates.get(this.currentDataFlowFieldInd);
                  NetflowV9Field field = this.decodeField(buf, fieldTemplate, this.outputValuesMode);
                  this.currentDataFlowFields.add(field);
                  this.currentDataFlowBytesToRead = this.currentDataFlowBytesToRead - fieldTemplate.getLength();
               }

               NetflowV9Message msg = new NetflowV9Message();
               msg.setSender(sender);
               msg.setRecipient(recipient);
               msg.setFlowKind(FlowKind.FLOWSET);
               msg.setOutputValuesMode(this.outputValuesMode);
               msg.setFlowRecordCount(this.count);
               msg.setSystemUptimeMs(this.sysUptimeMs);
               msg.setUnixSeconds(this.unixSeconds);
               msg.setSequenceNumber(this.packetSequenceNum);
               msg.setSourceId(this.sourceId);
               msg.setSourceIdBytes(this.sourceIdBytes);
               msg.setFields(this.currentDataFlowFields);
               msg.setFlowTemplateId(templateId);
               this.result.add(msg);
               ++this.readIndex;
               this.currentDataFlowFields = null;
               this.currentDataFlowFieldInd = -1;
            }

            this.currentDataFlowLength = null;
         }

         this.parentDecoder.doCheckpoint();
         this.currentFlowsetId = null;
      }

      LinkedList returnResults = new LinkedList(this.result);
      this.resetState();
      return returnResults;
   }

   private int readUnsignedShortAndCheckpoint(ByteBuf buf) {
      int val = buf.readUnsignedShort();
      this.parentDecoder.doCheckpoint();
      return val;
   }

   private long readUnsignedIntAndCheckpoint(ByteBuf buf) {
      long val = buf.readUnsignedInt();
      this.parentDecoder.doCheckpoint();
      return val;
   }

   private byte[] readBytesAndCheckpoint(ByteBuf buf, int size) {
      if (this.currentRawBytesIndex == null) {
         this.currentRawBytesIndex = 0;
         this.currentRawBytes = new byte[size];
      }

      while(this.currentRawBytesIndex < size) {
         buf.readBytes(this.currentRawBytes, this.currentRawBytesIndex, 1);
         this.parentDecoder.doCheckpoint();
         Integer var3 = this.currentRawBytesIndex;
         this.currentRawBytesIndex = this.currentRawBytesIndex + 1;
      }

      this.currentRawBytesIndex = null;
      return this.currentRawBytes;
   }

   public NetflowV9Field decodeField(ByteBuf byteBuf, NetflowV9FieldTemplate fieldTemplate, OutputValuesMode outputValuesMode) throws OnRecordErrorException {
      NetflowV9FieldType type = fieldTemplate.getType();
      int length = fieldTemplate.getLength();
      byte[] rawBytes = this.readBytesAndCheckpoint(byteBuf, length);
      Field interpretedValueField = null;
      if (outputValuesMode != OutputValuesMode.RAW_ONLY) {
         if (type == null) {
            interpretedValueField = getRawBytes(rawBytes);
         } else {
            switch (type) {
               case IN_BYTES:
               case IN_PKTS:
               case FLOWS:
                  interpretedValueField = getArbitraryLengthPositiveIntegralFromBytes(rawBytes);
                  break;
               case PROTOCOL:
               case SRC_TOS:
               case TCP_FLAGS:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case L4_SRC_PORT:
               case L4_DST_PORT:
                  interpretedValueField = getUnsignedShortField(rawBytes);
                  break;
               case SRC_MASK:
               case DST_MASK:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case INPUT_SNMP:
               case OUTPUT_SNMP:
                  interpretedValueField = getArbitraryLengthPositiveIntegralFromBytes(rawBytes);
                  break;
               case IPV4_SRC_ADDR:
               case IPV4_DST_ADDR:
               case IPV4_NEXT_HOP:
               case BGP_IPV4_NEXT_HOP:
                  interpretedValueField = Field.create(NetflowCommonDecoder.getIpV4Address(rawBytes));
                  break;
               case SRC_AS:
               case DST_AS:
                  interpretedValueField = getArbitraryLengthPositiveIntegralFromBytes(rawBytes);
                  break;
               case MUL_DST_PKTS:
               case MUL_DST_BYTES:
                  interpretedValueField = getArbitraryLengthPositiveIntegralFromBytes(rawBytes);
                  break;
               case LAST_SWITCHED:
               case FIRST_SWITCHED:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case OUT_BYTES:
               case OUT_PKTS:
                  interpretedValueField = getArbitraryLengthPositiveIntegralFromBytes(rawBytes);
                  break;
               case MIN_PKT_LNGTH:
               case MAX_PKT_LNGTH:
                  interpretedValueField = getUnsignedShortField(rawBytes);
                  break;
               case IPV6_SRC_ADDR:
               case IPV6_DST_ADDR:
               case IPV6_NEXT_HOP:
               case BGP_IPV6_NEXT_HOP:
                  interpretedValueField = getIPV6AddressAsString(rawBytes);
                  break;
               case IPV6_SRC_MASK:
               case IPV6_DST_MASK:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case IPV6_FLOW_LABEL:
                  interpretedValueField = getRawBytes(rawBytes);
                  break;
               case ICMP_TYPE:
                  interpretedValueField = getUnsignedShortField(rawBytes);
                  break;
               case MUL_IGMP_TYPE:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case SAMPLING_INTERVAL:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case SAMPLING_ALGORITHM:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case FLOW_ACTIVE_TIMEOUT:
               case FLOW_INACTIVE_TIMEOUT:
                  interpretedValueField = getUnsignedShortField(rawBytes);
                  break;
               case ENGINE_TYPE:
               case ENGINE_ID:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case TOTAL_BYTES_EXP:
               case TOTAL_PKTS_EXP:
               case TOTAL_FLOWS_EXP:
                  interpretedValueField = getArbitraryLengthPositiveIntegralFromBytes(rawBytes);
                  break;
               case IPV4_SRC_PREFIX:
               case IPV4_DST_PREFIX:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case MPLS_TOP_LABEL_TYPE:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case MPLS_TOP_LABEL_IP_ADDR:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case FLOW_SAMPLER_ID:
               case FLOW_SAMPLER_MODE:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case FLOW_SAMPLER_RANDOM_INTERVAL:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case MIN_TTL:
               case MAX_TTL:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case IPV4_IDENT:
                  interpretedValueField = getUnsignedShortField(rawBytes);
                  break;
               case DST_TOS:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case IN_SRC_MAC:
               case OUT_DST_MAC:
               case IN_DST_MAC:
               case OUT_SRC_MAC:
                  interpretedValueField = getMacAddress(rawBytes);
                  break;
               case SRC_VLAN:
               case DST_VLAN:
                  interpretedValueField = getUnsignedShortField(rawBytes);
                  break;
               case IP_PROTOCOL_VERSION:
               case DIRECTION:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case IPV6_OPTION_HEADERS:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case MPLS_LABEL_1:
               case MPLS_LABEL_2:
               case MPLS_LABEL_3:
               case MPLS_LABEL_4:
               case MPLS_LABEL_5:
               case MPLS_LABEL_6:
               case MPLS_LABEL_7:
               case MPLS_LABEL_8:
               case MPLS_LABEL_9:
               case MPLS_LABEL_10:
                  interpretedValueField = getRawBytes(rawBytes);
                  break;
               case IF_NAME:
               case IF_DESC:
               case SAMPLER_NAME:
                  interpretedValueField = getString(rawBytes);
                  break;
               case IN_PERMANENT_BYTES:
               case IN_PERMANENT_PKTS:
                  interpretedValueField = getArbitraryLengthPositiveIntegralFromBytes(rawBytes);
                  break;
               case FRAGMENT_OFFSET:
                  interpretedValueField = getUnsignedShortField(rawBytes);
                  break;
               case FORWARDING_STATUS:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case MPLS_PAL_RD:
                  interpretedValueField = getRawBytes(rawBytes);
                  break;
               case MPLS_PREFIX_LEN:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case SRC_TRAFFIC_INDEX:
               case DST_TRAFFIC_INDEX:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case APPLICATION_DESCRIPTION:
                  interpretedValueField = getString(rawBytes);
                  break;
               case APPLICATION_TAG:
                  interpretedValueField = getRawBytes(rawBytes);
                  break;
               case APPLICATION_NAME:
                  interpretedValueField = getString(rawBytes);
                  break;
               case POSTIP_DIFF_SERV_CODE_POINTS:
                  interpretedValueField = getUnsignedByteField(fieldTemplate.getTypeId(), rawBytes);
                  break;
               case REPLICATION_FACTOR:
                  interpretedValueField = getUnsignedIntField(rawBytes);
                  break;
               case LAYER2_PACKET_SECTION_OFFSET:
               case LAYER2_PACKET_SECTION_SIZE:
               case LAYER2_PACKET_SECTION_DATA:
                  interpretedValueField = getRawBytes(rawBytes);
                  break;
               default:
                  LOG.error("Type {} missing from switch in NetflowV9Decoder decodeField method", type.name());
                  interpretedValueField = getRawBytes(rawBytes);
            }
         }
      }

      return new NetflowV9Field(fieldTemplate, rawBytes, interpretedValueField);
   }

   public static Field getArbitraryLengthPositiveIntegralFromBytes(byte[] bytes) {
      BigInteger bigInt = new BigInteger(1, bytes);
      return Field.create(new BigDecimal(bigInt));
   }

   public static Field getUnsignedByteField(int typeId, byte[] bytes) throws OnRecordErrorException {
      if (bytes.length != 1) {
         throw new OnRecordErrorException(Errors.NETFLOW_12, new Object[]{typeId, bytes.length});
      } else {
         return Field.create(getUnsignedByte(bytes[0]));
      }
   }

   public static int getUnsignedByte(byte b) {
      return b & 255;
   }

   public static Field getIPV6AddressAsString(byte[] bytes) throws OnRecordErrorException {
      try {
         InetAddress addr = Inet6Address.getByAddress(bytes);
         return Field.create(addr.getHostAddress());
      } catch (UnknownHostException var2) {
         throw new OnRecordErrorException(Errors.NETFLOW_13, new Object[]{var2.getClass().getSimpleName(), var2.getMessage(), var2});
      }
   }

   public static Field getUnsignedIntField(byte[] bytes) {
      Utils.checkState(bytes.length == 4, "4 bytes required to parse an unsigned int");
      return Field.create(getUnsignedInt(bytes));
   }

   public static Field getUnsignedShortField(byte[] bytes) {
      Utils.checkState(bytes.length == 2, "2 bytes required to parse an unsigned short");
      short shortVal = Shorts.fromByteArray(bytes);
      int intVal = shortVal >= 0 ? shortVal : 65536 + shortVal;
      return Field.create(intVal);
   }

   private static long getUnsignedInt(byte[] bytes) {
      int intVal = Ints.fromByteArray(bytes);
      return (long)intVal & 4294967295L;
   }

   public static Field getMacAddress(byte[] bytes) {
      StringBuilder sb = new StringBuilder();

      for(int i = 0; i < bytes.length; ++i) {
         sb.append(String.format("%02X", bytes[i]));
         if (i < bytes.length - 1) {
            sb.append(":");
         }
      }

      return Field.create(sb.toString());
   }

   public static Field getString(byte[] bytes) {
      return Field.create(new String(bytes, Charsets.UTF_8));
   }

   public static Field getRawBytes(byte[] bytes) {
      return Field.create(bytes);
   }

   public void resetState() {
      this.readHeader = false;
      this.count = null;
      this.sysUptimeMs = null;
      this.unixSeconds = null;
      this.timestamp = 0L;
      this.packetSequenceNum = null;
      this.sourceIdBytes = null;
      this.engineType = 0;
      this.engineId = 0;
      this.sampling = 0;
      this.samplingInterval = 0;
      this.samplingMode = 0;
      this.packetId = null;
      this.readerId = null;
      this.readIndex = 0;
      this.sourceId = 0L;
      this.currentFlowsetId = null;
      this.currentTemplateFields = null;
      this.currentTemplateFieldCount = null;
      this.currentTemplateFieldInd = -1;
      this.currentTemplateLength = null;
      this.currentTemplateBytesToRead = -1;
      this.currentTemplateId = null;
      this.currentFieldType = null;
      this.currentFieldLength = null;
      this.currentDataFlowLength = null;
      this.currentDataFlowBytesToRead = null;
      this.currentDataFlowFieldInd = -1;
      this.currentDataFlowFields = null;
      this.currentOptionsTemplateFields = null;
      this.optionsTemplateScopeLength = null;
      this.optionsTemplateFieldsLength = null;
      this.currentRawBytes = null;
      this.currentRawBytesIndex = null;
      this.result.clear();
   }
}
