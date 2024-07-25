package com.streamsets.pipeline.stage.origin.opcua;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Stopwatch;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.util.EscapeUtil;
import com.streamsets.pipeline.api.*;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
import org.eclipse.milo.opcua.stack.core.AttributeId;
import org.eclipse.milo.opcua.stack.core.Identifiers;
import org.eclipse.milo.opcua.stack.core.StatusCodes;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.ByteString;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.DateTime;
import org.eclipse.milo.opcua.stack.core.types.builtin.ExpandedNodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.ExtensionObject;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UByte;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UInteger;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.ULong;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned;
import org.eclipse.milo.opcua.stack.core.types.enumerated.BrowseDirection;
import org.eclipse.milo.opcua.stack.core.types.enumerated.BrowseResultMask;
import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
import org.eclipse.milo.opcua.stack.core.types.enumerated.NodeClass;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.types.structured.BrowseDescription;
import org.eclipse.milo.opcua.stack.core.types.structured.BrowseResult;
import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;
import org.eclipse.milo.opcua.stack.core.types.structured.ReferenceDescription;
import org.eclipse.milo.opcua.stack.core.util.ConversionUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OpcUaClientSource implements PushSource {
   private static final Logger LOG = LoggerFactory.getLogger(OpcUaClientSource.class);
   private static final String SSL_CONFIG_PREFIX = "conf.connection.tlsConfig.";
   private static final String SOURCE_TIME_FIELD_NAME = "sourceTime";
   private static final String SOURCE_PICO_SECONDS_FIELD_NAME = "sourcePicoSeconds";
   private static final String SERVER_TIME_FIELD_NAME = "serverTime";
   private static final String SERVER_PICO_SECONDS_FIELD_NAME = "serverPicoSeconds";
   private static final String STATUS_CODE_FIELD_NAME = "statusCode";
   private static final String STATUS_CODE_STR_FIELD_NAME = "statusCodeStr";
   private static final String VALUE_FIELD_NAME = "value";
   private final OpcUaClientSourceConfigBean conf;
   private PushSource.Context context;
   private final AtomicLong counter = new AtomicLong();
   private BlockingQueue<Exception> errorQueue;
   private List<Exception> errorList;
   private final AtomicLong clientHandles = new AtomicLong(1L);
   private OpcUaClient opcUaClient;
   private List<NodeId> nodeIds;
   private NodeId rootNodeId;
   private volatile boolean destroyed = false;
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   private Stopwatch stopwatch = null;

   OpcUaClientSource(OpcUaClientSourceConfigBean conf) {
      this.conf = conf;
   }

   public int getNumberOfThreads() {
      return 1;
   }

   public List init(Stage.Info info, PushSource.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.errorQueue = new ArrayBlockingQueue(100);
      this.errorList = new ArrayList(100);
      SecurityPolicy securityPolicy = this.conf.connection.securityPolicy.getSecurityPolicy();
      if (!securityPolicy.equals(SecurityPolicy.None) && !this.conf.connection.tlsConfig.isEnabled()) {
         issues.add(context.createConfigIssue(Groups.SECURITY.name(), "conf.connection.tlsConfig.tlsEnabled", Errors.OPC_UA_06, new Object[]{this.conf.connection.securityPolicy.getLabel()}));
         return issues;
      } else {
         if (this.conf.connection.tlsConfig.isEnabled()) {
            this.conf.connection.tlsConfig.init(context, Groups.SECURITY.name(), "conf.connection.tlsConfig.", issues);
         }

         try {
            this.opcUaClient = OpcUaClientUtils.createClient(this.conf);
            this.opcUaClient.connect().get();
         } catch (Exception var6) {
            issues.add(context.createConfigIssue(Groups.OPC_UA.name(), "conf.resourceUrl", Errors.OPC_UA_02, new Object[]{var6.getLocalizedMessage()}));
         }

         if (this.conf.readMode != OpcUaReadMode.BROWSE_NODES) {
            this.initializeNodeIds(issues);
         }

         if (this.conf.nodeIdConfigs.isEmpty() && this.conf.readMode != OpcUaReadMode.BROWSE_NODES) {
            issues.add(context.createConfigIssue(Groups.NODE_IDS.name(), "conf.nodeIdConfigs", Errors.OPC_UA_03, new Object[0]));
         }

         return issues;
      }
   }

   public void produce(Map map, int i) throws StageException {
      try {
         switch (this.conf.readMode) {
            case POLLING:
               this.pollForData();
               break;
            case SUBSCRIBE:
               this.subscribeForData();
               break;
            case BROWSE_NODES:
               this.browseNodes();
               this.dispatchReceiverErrors(0L);
               return;
         }

         while(!this.context.isStopped()) {
            this.dispatchReceiverErrors(100L);
         }

      } catch (Exception var4) {
         throw new StageException(Errors.OPC_UA_02, new Object[]{var4, var4});
      }
   }

   private void initializeNodeIds(List issues) {
      try {
         this.nodeIds = new ArrayList();
         if (this.conf.nodeIdFetchMode.equals(NodeIdFetchMode.BROWSE)) {
            this.rootNodeId = Identifiers.RootFolder;
            switch (this.conf.rootIdentifierType) {
               case NUMERIC:
                  this.rootNodeId = new NodeId(this.conf.rootNamespaceIndex, Integer.parseInt(this.conf.rootIdentifier));
                  break;
               case STRING:
                  this.rootNodeId = new NodeId(this.conf.rootNamespaceIndex, this.conf.rootIdentifier);
                  break;
               case UUID:
                  this.rootNodeId = new NodeId(this.conf.rootNamespaceIndex, UUID.fromString(this.conf.rootIdentifier));
                  break;
               case OPAQUE:
                  this.rootNodeId = new NodeId(this.conf.rootNamespaceIndex, new ByteString(this.conf.rootIdentifier.getBytes()));
            }

            this.conf.nodeIdConfigs = new ArrayList();
            this.browseNode(this.rootNodeId, this.nodeIds, issues, new HashMap());
            if (this.nodeIds.isEmpty()) {
               issues.add(this.context.createConfigIssue(Groups.NODE_IDS.name(), "conf.rootIdentifier", Errors.OPC_UA_07, new Object[0]));
            }
         } else {
            if (this.conf.nodeIdFetchMode.equals(NodeIdFetchMode.FILE)) {
               try {
                  this.conf.nodeIdConfigs = Arrays.asList((NodeIdConfig[])OBJECT_MAPPER.readValue(this.conf.nodeIdConfigsFilePath, NodeIdConfig[].class));
               } catch (Exception var4) {
                  issues.add(this.context.createConfigIssue(Groups.NODE_IDS.name(), "conf.nodeIdConfigsFilePath", Errors.OPC_UA_04, new Object[]{var4.getLocalizedMessage()}));
                  return;
               }
            }

            Iterator var2 = this.conf.nodeIdConfigs.iterator();

            while(var2.hasNext()) {
               NodeIdConfig nodeIdConfig = (NodeIdConfig)var2.next();
               if (this.conf.nodeIdFetchMode.equals(NodeIdFetchMode.FILE) && (nodeIdConfig.field.isEmpty() || nodeIdConfig.identifier.isEmpty())) {
                  issues.add(this.context.createConfigIssue(Groups.NODE_IDS.name(), "conf.nodeIdConfigsFilePath", Errors.OPC_UA_11, new Object[]{nodeIdConfig}));
                  break;
               }

               switch (nodeIdConfig.identifierType) {
                  case NUMERIC:
                     this.nodeIds.add(new NodeId(nodeIdConfig.namespaceIndex, Integer.parseInt(nodeIdConfig.identifier)));
                     break;
                  case STRING:
                     this.nodeIds.add(new NodeId(nodeIdConfig.namespaceIndex, nodeIdConfig.identifier));
                     break;
                  case UUID:
                     this.nodeIds.add(new NodeId(nodeIdConfig.namespaceIndex, UUID.fromString(nodeIdConfig.identifier)));
                     break;
                  case OPAQUE:
                     this.nodeIds.add(new NodeId(nodeIdConfig.namespaceIndex, new ByteString(nodeIdConfig.identifier.getBytes())));
               }
            }
         }
      } catch (Exception var5) {
         issues.add(this.context.createConfigIssue(Groups.NODE_IDS.name(), "conf.nodeIdConfigs", Errors.OPC_UA_04, new Object[]{var5.getLocalizedMessage()}));
      }

   }

   private void refreshNodeIds() {
      if (this.conf.nodeIdFetchMode.equals(NodeIdFetchMode.BROWSE)) {
         if (this.stopwatch == null) {
            this.stopwatch = Stopwatch.createStarted();
         } else if (this.stopwatch.elapsed(TimeUnit.SECONDS) > this.conf.refreshNodeIdsInterval) {
            try {
               List newNodeIds = new ArrayList();
               this.conf.nodeIdConfigs = new ArrayList();
               this.browseNode(this.rootNodeId, newNodeIds, new ArrayList(), new HashMap());
               if (!newNodeIds.isEmpty()) {
                  this.nodeIds = newNodeIds;
               }
            } catch (Exception var5) {
               this.errorQueue.offer(new StageException(Errors.OPC_UA_08, new Object[]{var5.getMessage(), var5}));
               this.reConnect();
            } finally {
               this.stopwatch.reset().start();
            }
         }
      }

   }

   private void reConnect() {
      try {
         this.opcUaClient.disconnect().get((long)this.conf.requestTimeoutMillis, TimeUnit.MILLISECONDS);
         this.opcUaClient = OpcUaClientUtils.createClient(this.conf);
         this.opcUaClient.connect().get((long)this.conf.requestTimeoutMillis, TimeUnit.MILLISECONDS);
      } catch (Exception var2) {
         LOG.error(Errors.OPC_UA_02.getMessage(), var2.getMessage(), var2);
         this.errorQueue.offer(new StageException(Errors.OPC_UA_02, new Object[]{var2.getMessage(), var2}));
      }

   }

   private void pollForData() {
      if (!this.destroyed) {
         this.refreshNodeIds();
         this.opcUaClient.readValues(0.0, TimestampsToReturn.Both, this.nodeIds).thenAccept(values -> {
            try {
               this.process(values, System.currentTimeMillis() + "." + this.counter.getAndIncrement(), null);
            } catch (Exception var3) {
               LOG.error(Errors.OPC_UA_09.getMessage(), var3.getMessage(), var3);
               this.errorQueue.offer(new StageException(Errors.OPC_UA_09, new Object[]{var3.getMessage(), var3}));
            }

            if (ThreadUtil.sleep(this.conf.pollingInterval)) {
               this.pollForData();
            }

         }).exceptionally(ex -> {
            LOG.warn(Errors.OPC_UA_12.getMessage(), ex.getMessage());
            this.errorQueue.offer(new StageException(Errors.OPC_UA_12, new Object[]{ex.getMessage(), ex}));
            this.reConnect();
            if (ThreadUtil.sleep(this.conf.pollingInterval)) {
               this.pollForData();
            }

            return null;
         });
      }
   }

   private void subscribeForData() {
      try {
         UaSubscription subscription = (UaSubscription)this.opcUaClient.getSubscriptionManager().createSubscription(1000.0).get();
         List monitoredItemCreateRequests = new ArrayList();
         this.nodeIds.forEach((nodeId) -> {
            ReadValueId readValueId = new ReadValueId(nodeId, AttributeId.Value.uid(), null, QualifiedName.NULL_VALUE);
            UInteger clientHandle = Unsigned.uint(this.clientHandles.getAndIncrement());
            MonitoringParameters parameters = new MonitoringParameters(clientHandle, 1000.0, null, Unsigned.uint(10), true);
            MonitoredItemCreateRequest request = new MonitoredItemCreateRequest(readValueId, MonitoringMode.Reporting, parameters);
            monitoredItemCreateRequests.add(request);
         });
         UaSubscription.ItemCreationCallback onItemCreated = (itemx, id) -> {
            itemx.setValueConsumer(this::onSubscriptionValue);
         };
         List items = (List)subscription.createMonitoredItems(TimestampsToReturn.Both, monitoredItemCreateRequests, onItemCreated).get();
         Iterator var5 = items.iterator();

         while(var5.hasNext()) {
            UaMonitoredItem item = (UaMonitoredItem)var5.next();
            if (item.getStatusCode().isGood()) {
               LOG.debug("item created for nodeId={}", item.getReadValueId().getNodeId());
            } else {
               LOG.error(Errors.OPC_UA_05.getMessage(), item.getReadValueId().getNodeId(), item.getStatusCode());
               this.errorQueue.offer(new StageException(Errors.OPC_UA_05, new Object[]{item.getReadValueId().getNodeId(), item.getStatusCode()}));
            }
         }
      } catch (ExecutionException | InterruptedException var7) {
         this.errorQueue.offer(var7);
      }

   }

   private void onSubscriptionValue(UaMonitoredItem item, DataValue value) {
      LOG.debug("subscription value received: item={}, value={}", item.getReadValueId().getNodeId(), value.getValue());

      try {
         String fieldName = EscapeUtil.singleQuoteEscape(item.getReadValueId().getNodeId().getIdentifier().toString());
         this.process(ImmutableList.of(value), item.getReadValueId().getNodeId() + "." + this.counter.getAndIncrement(), fieldName);
      } catch (Exception var4) {
         LOG.error(Errors.OPC_UA_09.getMessage(), var4.getMessage(), var4);
         this.errorQueue.offer(new StageException(Errors.OPC_UA_09, new Object[]{var4.getMessage(), var4}));
      }

   }

   private void process(List<DataValue> dataValues, String recordSourceId, String subscribeFieldName) {
      BatchContext batchContext = this.context.startBatch();
      Record record = this.context.createRecord(recordSourceId);
      record.set("/", Field.create(new LinkedHashMap()));
      int[] idx = new int[]{0};
      dataValues.forEach((dataValue) -> {
         String fieldName;
         if (this.conf.readMode.equals(OpcUaReadMode.SUBSCRIBE)) {
            fieldName = subscribeFieldName;
         } else {
            int var10004 = idx[0];
            int var10001 = idx[0];
            idx[0] = var10004 + 1;
            NodeIdConfig nodeIdConfig = (NodeIdConfig)this.conf.nodeIdConfigs.get(var10001);
            fieldName = nodeIdConfig.field;
         }

         if (!fieldName.startsWith("/")) {
            fieldName = "/" + fieldName;
         }

         Field.Type fieldType = Type.STRING;
         Object value = dataValue.getValue().getValue();
         Optional nodeIdOptional = dataValue.getValue().getDataType();
         int typeId = 12;
         if (nodeIdOptional.isPresent()) {
            UInteger identifier = (UInteger)((ExpandedNodeId)nodeIdOptional.get()).getIdentifier();
            typeId = identifier.intValue();
         }

         boolean isArray = false;
         Object[] arrValue = null;
         if (value != null && value.getClass().isArray()) {
            isArray = true;
            arrValue = (Object[])value;
            fieldType = Type.LIST;
         }

         ArrayList byteStringFieldList;
         Object[] var13;
         int var14;
         int var15;
         Object anArrValue;
         switch (typeId) {
            case 1:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.BOOLEAN, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.BOOLEAN;
               }
               break;
            case 2:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.BYTE, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.BYTE;
               }
               break;
            case 3:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     if (anArrValue != null) {
                        UByte uBytex = (UByte)anArrValue;
                        anArrValue = uBytex.byteValue();
                     }

                     byteStringFieldList.add(Field.create(Type.BYTE, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.BYTE;
                  if (value != null) {
                     UByte uByte = (UByte)value;
                     value = uByte.byteValue();
                  }
               }
               break;
            case 4:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.INTEGER, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.INTEGER;
               }
               break;
            case 5:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     if (anArrValue != null) {
                        UShort uShortx = (UShort)anArrValue;
                        anArrValue = uShortx.intValue();
                     }

                     byteStringFieldList.add(Field.create(Type.INTEGER, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.INTEGER;
                  if (value != null) {
                     UShort uShort = (UShort)value;
                     value = uShort.intValue();
                  }
               }
               break;
            case 6:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.INTEGER, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.INTEGER;
               }
               break;
            case 7:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     if (anArrValue != null) {
                        UInteger uIntegerx = (UInteger)anArrValue;
                        anArrValue = uIntegerx.intValue();
                     }

                     byteStringFieldList.add(Field.create(Type.INTEGER, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.INTEGER;
                  if (value != null) {
                     UInteger uInteger = (UInteger)value;
                     value = uInteger.intValue();
                  }
               }
               break;
            case 8:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.LONG, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.LONG;
               }
               break;
            case 9:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     if (anArrValue != null) {
                        ULong uLongx = (ULong)anArrValue;
                        anArrValue = uLongx.longValue();
                     }

                     byteStringFieldList.add(Field.create(Type.LONG, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.LONG;
                  if (value != null) {
                     ULong uLong = (ULong)value;
                     value = uLong.longValue();
                  }
               }
               break;
            case 10:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.FLOAT, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.FLOAT;
               }
               break;
            case 11:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.DOUBLE, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.DOUBLE;
               }
               break;
            case 12:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.STRING, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.STRING;
               }
               break;
            case 13:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     if (anArrValue != null) {
                        DateTime dateTime = (DateTime)anArrValue;
                        anArrValue = dateTime.getJavaDate();
                     }

                     byteStringFieldList.add(Field.create(Type.DATETIME, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.DATETIME;
                  if (value != null) {
                     DateTime dateTimex = (DateTime)value;
                     value = dateTimex.getJavaDate();
                  }
               }
               break;
            case 14:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     if (anArrValue != null) {
                        anArrValue = anArrValue.toString();
                     }

                     byteStringFieldList.add(Field.create(Type.STRING, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.STRING;
                  if (value != null) {
                     value = value.toString();
                  }
               }
               break;
            case 15:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     if (anArrValue != null) {
                        ByteString byteString = (ByteString)anArrValue;
                        anArrValue = byteString.bytes();
                     }

                     byteStringFieldList.add(Field.create(Type.BYTE_ARRAY, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.BYTE_ARRAY;
                  if (value != null) {
                     ByteString byteStringx = (ByteString)value;
                     value = byteStringx.bytes();
                  }
               }
               break;
            default:
               if (isArray) {
                  byteStringFieldList = new ArrayList();
                  var13 = arrValue;
                  var14 = arrValue.length;

                  for(var15 = 0; var15 < var14; ++var15) {
                     anArrValue = var13[var15];
                     byteStringFieldList.add(Field.create(Type.STRING, anArrValue));
                  }

                  value = byteStringFieldList;
               } else {
                  fieldType = Type.STRING;
               }
         }

         LinkedHashMap valueMap = new LinkedHashMap();
         if (dataValue.getSourceTime() != null) {
            valueMap.put("sourceTime", Field.createDatetime(dataValue.getSourceTime().getJavaDate()));
         } else {
            valueMap.put("sourceTime", Field.create(Type.LONG, null));
         }

         if (dataValue.getSourcePicoseconds() != null) {
            valueMap.put("sourcePicoSeconds", Field.create(dataValue.getSourcePicoseconds().longValue()));
         } else {
            valueMap.put("sourcePicoSeconds", Field.create(Type.LONG, 0));
         }

         if (dataValue.getServerTime() != null) {
            valueMap.put("serverTime", Field.createDatetime(dataValue.getServerTime().getJavaDate()));
         } else {
            valueMap.put("serverTime", Field.create(Type.LONG, null));
         }

         if (dataValue.getServerPicoseconds() != null) {
            valueMap.put("serverPicoSeconds", Field.create(dataValue.getServerPicoseconds().longValue()));
         } else {
            valueMap.put("serverPicoSeconds", Field.create(Type.LONG, 0));
         }

         if (dataValue.getStatusCode() != null) {
            valueMap.put("statusCode", Field.create(dataValue.getStatusCode().getValue()));
            StatusCodes.lookup(dataValue.getStatusCode().getValue()).ifPresent((nameAndDesc) -> {
               valueMap.put("statusCodeStr", Field.create(nameAndDesc[0]));
            });
         } else {
            valueMap.put("statusCode", Field.create(Type.LONG, null));
            valueMap.put("statusCodeStr", Field.create(Type.STRING, null));
         }

         valueMap.put("value", Field.create(fieldType, value));
         record.set(fieldName, Field.createListMap(valueMap));
      });
      batchContext.getBatchMaker().addRecord(record, new String[0]);
      this.context.processBatch(batchContext);
   }

   private void dispatchReceiverErrors(long intervalMillis) {
      if (intervalMillis > 0L) {
         try {
            Thread.sleep(intervalMillis);
         } catch (InterruptedException var5) {
         }
      }

      this.errorList.clear();
      this.errorQueue.drainTo(this.errorList);
      Iterator var3 = this.errorList.iterator();

      while(var3.hasNext()) {
         Exception exception = (Exception)var3.next();
         this.context.reportError(exception);
      }

   }

   private void browseNode(NodeId browseRoot, List nodeIdList, List issues, Map visitedMap) {
      if (!visitedMap.containsKey(browseRoot.getIdentifier().toString())) {
         visitedMap.put(browseRoot.getIdentifier().toString(), true);
         BrowseDescription browse = new BrowseDescription(browseRoot, BrowseDirection.Forward, Identifiers.References, true, Unsigned.uint(NodeClass.Object.getValue() | NodeClass.Variable.getValue()), Unsigned.uint(BrowseResultMask.All.getValue()));

         try {
            BrowseResult browseResult = (BrowseResult)this.opcUaClient.browse(browse).get();
            List references = ConversionUtil.toList(browseResult.getReferences());
            Iterator var8 = references.iterator();

            while(var8.hasNext()) {
               ReferenceDescription rd = (ReferenceDescription)var8.next();
               if (!visitedMap.containsKey(rd.getNodeId().getIdentifier().toString())) {
                  if (rd.getNodeClass().equals(NodeClass.Variable)) {
                     NodeId nodeId = null;
                     NodeIdConfig nodeIdConfig = new NodeIdConfig();
                     switch (rd.getNodeId().getType()) {
                        case Numeric:
                           nodeId = new NodeId(rd.getNodeId().getNamespaceIndex().intValue(), Integer.parseInt(rd.getNodeId().getIdentifier().toString()));
                           nodeIdConfig.field = rd.getBrowseName().getName() + "_" + rd.getNodeId().getIdentifier().toString();
                           break;
                        case String:
                           nodeId = new NodeId(rd.getNodeId().getNamespaceIndex().intValue(), rd.getNodeId().getIdentifier().toString());
                           nodeIdConfig.field = rd.getNodeId().getIdentifier().toString();
                           break;
                        case Guid:
                           nodeId = new NodeId(rd.getNodeId().getNamespaceIndex().intValue(), UUID.fromString(rd.getNodeId().getIdentifier().toString()));
                           nodeIdConfig.field = rd.getBrowseName().getName() + "_" + rd.getNodeId().getIdentifier().toString();
                           break;
                        case Opaque:
                           nodeId = new NodeId(rd.getNodeId().getNamespaceIndex().intValue(), new ByteString(rd.getNodeId().getIdentifier().toString().getBytes()));
                           nodeIdConfig.field = rd.getBrowseName().getName() + "_" + rd.getNodeId().getIdentifier().toString();
                     }

                     nodeIdList.add(nodeId);
                     this.conf.nodeIdConfigs.add(nodeIdConfig);
                  }

                  rd.getNodeId().local(this.opcUaClient.getNamespaceTable()).ifPresent((nodeIdx) -> {
                     this.browseNode(nodeIdx, nodeIdList, issues, visitedMap);
                  });
               }
            }
         } catch (ExecutionException | InterruptedException var12) {
            LOG.error("Browsing nodeId={} failed: {}", new Object[]{browseRoot, var12.getMessage(), var12});
            this.errorQueue.offer(new StageException(Errors.OPC_UA_08, new Object[]{var12.getMessage(), var12}));
            issues.add(this.context.createConfigIssue(Groups.NODE_IDS.name(), "conf.rootIdentifier", Errors.OPC_UA_08, new Object[]{var12.getMessage()}));
         }

      }
   }

   private void browseNodes() {
      LinkedHashMap rootFieldMap = new LinkedHashMap();
      Map visitedMap = new HashMap();
      this.browseNode(Identifiers.RootFolder, rootFieldMap, visitedMap);
      BatchContext batchContext = this.context.startBatch();
      String requestId = System.currentTimeMillis() + "." + this.counter.getAndIncrement();
      Record record = this.context.createRecord(requestId);
      record.set("/", Field.create(rootFieldMap));
      batchContext.getBatchMaker().addRecord(record, new String[0]);
      this.context.processBatch(batchContext);
   }

   private void browseNode(NodeId browseRoot, LinkedHashMap rootFieldMap, Map visitedMap) {
      if (!visitedMap.containsKey(browseRoot.getIdentifier().toString())) {
         visitedMap.put(browseRoot.getIdentifier().toString(), true);
         BrowseDescription browse = new BrowseDescription(browseRoot, BrowseDirection.Forward, Identifiers.References, true, Unsigned.uint(NodeClass.Object.getValue() | NodeClass.Variable.getValue()), Unsigned.uint(BrowseResultMask.All.getValue()));

         try {
            BrowseResult browseResult = (BrowseResult)this.opcUaClient.browse(browse).get();
            List references = ConversionUtil.toList(browseResult.getReferences());
            Iterator var7 = references.iterator();

            while(var7.hasNext()) {
               ReferenceDescription rd = (ReferenceDescription)var7.next();
               if (!visitedMap.containsKey(rd.getNodeId().getIdentifier().toString())) {
                  LinkedHashMap fieldMap = new LinkedHashMap();
                  fieldMap.put("name", Field.create(rd.getBrowseName().getName()));
                  fieldMap.put("nameSpaceIndex", Field.create(rd.getNodeId().getNamespaceIndex().intValue()));
                  fieldMap.put("identifierType", Field.create(rd.getNodeId().getType().name()));
                  fieldMap.put("identifier", Field.create(rd.getNodeId().getIdentifier().toString()));
                  rd.getNodeId().local(this.opcUaClient.getNamespaceTable()).ifPresent((nodeId) -> {
                     if (!nodeId.equals(browseRoot)) {
                        LinkedHashMap childrenMap = new LinkedHashMap();
                        this.browseNode(nodeId, childrenMap, visitedMap);
                        if (!childrenMap.isEmpty()) {
                           fieldMap.put("children", Field.create(childrenMap));
                        }
                     }

                  });
                  rootFieldMap.put(rd.getBrowseName().getName(), Field.create(fieldMap));
               }
            }
         } catch (ExecutionException | InterruptedException var10) {
            LOG.error(Errors.OPC_UA_10.getMessage(), new Object[]{browseRoot, var10.getMessage(), var10});
            this.errorQueue.offer(new StageException(Errors.OPC_UA_10, new Object[]{browseRoot, var10.getMessage(), var10}));
         }

      }
   }

   public void destroy() {
      if (this.opcUaClient != null) {
         try {
            this.destroyed = true;
            this.opcUaClient.disconnect().get();
         } catch (ExecutionException | InterruptedException var2) {
            LOG.error("Failed during OPC UA Client disconnect call: {}", var2.getMessage());
         }
      }

   }
}
