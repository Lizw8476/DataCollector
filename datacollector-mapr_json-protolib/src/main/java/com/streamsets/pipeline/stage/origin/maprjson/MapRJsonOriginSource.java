package com.streamsets.pipeline.stage.origin.maprjson;

import com.mapr.db.MapRDB;
import com.mapr.db.Table;
import com.mapr.db.exceptions.DBException;
import com.mapr.org.apache.hadoop.hbase.util.Bytes;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.lang3.StringUtils;
import org.ojai.Document;
import org.ojai.DocumentStream;
import org.ojai.Value.Type;
import org.ojai.store.QueryCondition;
import org.ojai.store.QueryCondition.Op;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapRJsonOriginSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(MapRJsonOriginSource.class);
   private static final String MAPR_ID = "_id";
   private Table table;
   private MapRJsonOriginConfigBean conf;
   private DataParserFactory parserFactory;
   private DocumentStream documentStream = null;
   private Iterator iter;
   private long noMoreRecordsTime = 0L;
   private Base64 b64 = new Base64();
   private Map jsonDataTypes = new HashMap();
   private int binaryColumnWidth = 0;

   public MapRJsonOriginSource(MapRJsonOriginConfigBean mapRJsonOriginConfigBean) {
      this.conf = mapRJsonOriginConfigBean;
   }

   protected List init() {
      List issues = super.init();
      if (StringUtils.isEmpty(this.conf.tableName)) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MAPR_JSON_ORIGIN.name(), "tableName", Errors.MAPR_JSON_ORIGIN_01, new Object[0]));
      }

      DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
      dataFormatConfig.jsonMaxObjectLen = this.conf.jsonMaxObjectLen;
      if (!dataFormatConfig.init(this.getContext(), DataFormat.JSON, Groups.MAPR_JSON_ORIGIN.getLabel(), "mapRJsonOriginConfigBean", issues)) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MAPR_JSON_ORIGIN.name(), "Initialize dataFormatConfig", Errors.MAPR_JSON_ORIGIN_11, new Object[0]));
      }

      this.parserFactory = dataFormatConfig.getParserFactory();
      this.getTable(issues);
      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      int batchSize = Math.min(maxBatchSize, this.conf.basic.maxBatchSize);
      if (this.noMoreRecordsTime > 0L) {
         this.takeANap();
      }

      if (this.jsonDataTypes.isEmpty() && !this.gatherJsonDataTypes()) {
         this.noMoreRecordsTime = System.currentTimeMillis();
         return "";
      } else {
         if (this.documentStream == null) {
            try {
               this.documentStream = this.createDocumentStream(lastSourceOffset);
               this.iter = this.documentStream.iterator();
            } catch (StageException var11) {
               LOG.error(Errors.MAPR_JSON_ORIGIN_03.getMessage(), lastSourceOffset, var11);
               throw new OnRecordErrorException(Errors.MAPR_JSON_ORIGIN_03, new Object[]{lastSourceOffset, var11});
            }
         }

         String endOffset = "";

         for(int i = 0; i < batchSize; ++i) {
            if (!this.iter.hasNext()) {
               this.documentStream.close();
               this.documentStream = null;
               this.noMoreRecordsTime = System.currentTimeMillis();
               break;
            }

            Document document;
            try {
               document = (Document)this.iter.next();
            } catch (NoSuchElementException var10) {
               LOG.error(Errors.MAPR_JSON_ORIGIN_10.getMessage(), var10);
               throw new StageException(Errors.MAPR_JSON_ORIGIN_10, new Object[]{var10});
            }

            endOffset = this.getDocumentKey(document);
            Record record = this.createRecordFromJSON(lastSourceOffset, document);
            batchMaker.addRecord(record, new String[0]);
         }

         if (lastSourceOffset == null) {
            lastSourceOffset = "";
         }

         return StringUtils.isEmpty(endOffset) ? lastSourceOffset : endOffset;
      }
   }

   private boolean gatherJsonDataTypes() throws StageException {
      try {
         DocumentStream docs = this.table.find();

         label59: {
            boolean var3;
            try {
               Iterator it = docs.iterator();
               if (it.hasNext()) {
                  Document doc = (Document)it.next();
                  this.jsonDataTypes.clear();
                  Map m = doc.asMap();
                  Set names = m.keySet();
                  Iterator var6 = names.iterator();

                  while(var6.hasNext()) {
                     String s = (String)var6.next();
                     this.jsonDataTypes.put(s, doc.getValue(s).getType());
                  }

                  if (this.jsonDataTypes.get("_id") == Type.BINARY) {
                     ByteBuffer bb = doc.getValue("_id").getBinary();
                     this.binaryColumnWidth = bb.capacity();
                  }
                  break label59;
               }

               var3 = false;
            } catch (Throwable var9) {
               if (docs != null) {
                  try {
                     docs.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (docs != null) {
               docs.close();
            }

            return var3;
         }

         if (docs != null) {
            docs.close();
         }

         return true;
      } catch (DBException var10) {
         LOG.error(Errors.MAPR_JSON_ORIGIN_12.getMessage(), var10);
         throw new OnRecordErrorException(Errors.MAPR_JSON_ORIGIN_12, new Object[]{var10});
      }
   }

   private Record createRecordFromJSON(String lastSourceOffset, Document document) throws StageException {
      DataParser parser;
      try {
         if (this.jsonDataTypes.get("_id") == Type.BINARY) {
            ByteBuffer bb = document.getIdBinary();
            String str;
            switch (bb.array().length) {
               case 2:
                  Short s = Bytes.toShort(bb.array());
                  str = s.toString();
                  break;
               case 4:
                  Integer i = Bytes.toInt(bb.array());
                  str = i.toString();
                  break;
               case 8:
                  Long l = Bytes.toLong(bb.array());
                  str = l.toString();
                  break;
               default:
                  str = Bytes.toString(bb.array());
            }

            document.set("_id", str);
         }

         if ((parser = this.parserFactory.getParser(lastSourceOffset, document.asJsonString())) == null) {
            LOG.error(Errors.MAPR_JSON_ORIGIN_05.getMessage());
            throw new OnRecordErrorException(Errors.MAPR_JSON_ORIGIN_05, new Object[0]);
         }
      } catch (DataParserException var11) {
         LOG.error(Errors.MAPR_JSON_ORIGIN_05.getMessage(), var11);
         throw new OnRecordErrorException(Errors.MAPR_JSON_ORIGIN_05, new Object[]{var11});
      }

      try {
         Record record = parser.parse();
         return record;
      } catch (DataParserException | IOException var10) {
         LOG.error(Errors.MAPR_JSON_ORIGIN_04.getMessage(), var10);
         throw new OnRecordErrorException(Errors.MAPR_JSON_ORIGIN_04, new Object[]{var10});
      }
   }

   private String getDocumentKey(Document document) {
      String ans = "";
      if (this.jsonDataTypes.get("_id") == Type.BINARY) {
         ByteBuffer bb = document.getBinary("_id");
         ans = new String(this.b64.encode(bb.array()));
      } else if (this.jsonDataTypes.get("_id") == Type.STRING) {
         ans = document.getString("_id");
      }

      return ans;
   }

   private void takeANap() throws StageException {
      long latency = Math.abs(System.currentTimeMillis() - this.noMoreRecordsTime);
      long napTime;
      if (latency > 0L && latency < (long)this.conf.basic.maxWaitTime) {
         napTime = Math.min((long)this.conf.basic.maxWaitTime, (long)this.conf.basic.maxWaitTime - latency);
      } else {
         napTime = (long)this.conf.basic.maxWaitTime;
      }

      this.noMoreRecordsTime = 0L;
      if (napTime > 0L) {
         try {
            Thread.sleep(napTime);
         } catch (InterruptedException var6) {
            LOG.error("Thread.sleep() failed ", var6.getMessage(), var6);
            Thread.currentThread().interrupt();
            throw new StageException(Errors.MAPR_JSON_ORIGIN_07, new Object[]{var6});
         }
      }

   }

   private void getTable(List issues) {
      try {
         this.table = MapRDB.getTable(this.conf.tableName);
      } catch (DBException var3) {
         LOG.error(Errors.MAPR_JSON_ORIGIN_06.getMessage(), this.conf.tableName, var3);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MAPR_JSON_ORIGIN.name(), this.conf.tableName, Errors.MAPR_JSON_ORIGIN_06, new Object[]{var3}));
      }

   }

   private DocumentStream createDocumentStream(String lastSourceOffset) throws StageException {
      String start = "";
      boolean starting = true;
      if (StringUtils.isEmpty(lastSourceOffset)) {
         if (this.jsonDataTypes.get("_id") == Type.BINARY && !this.conf.startValue.isEmpty()) {
            starting = true;
            start = this.convertStartValueToBinary();
         } else if (this.jsonDataTypes.get("_id") == Type.STRING) {
            starting = true;
            start = this.conf.startValue;
         }
      } else {
         starting = false;
         start = lastSourceOffset;
      }

      QueryCondition condition;
      QueryCondition.Op qcOp;
      if (this.jsonDataTypes.get("_id") == Type.BINARY) {
         byte[] byteVal;
         try {
            byteVal = this.b64.decode(start);
         } catch (DBException var9) {
            LOG.error(Errors.MAPR_JSON_ORIGIN_08.getMessage(), start, var9);
            throw new OnRecordErrorException(Errors.MAPR_JSON_ORIGIN_08, new Object[]{start, var9});
         }

         try {
            qcOp = this.conditionOp(starting);
            condition = MapRDB.newCondition().is("_id", qcOp, ByteBuffer.wrap(byteVal)).build();
            this.documentStream = this.table.find(condition);
         } catch (DBException var8) {
            LOG.error(Errors.MAPR_JSON_ORIGIN_08.getMessage(), start, var8);
            throw new StageException(Errors.MAPR_JSON_ORIGIN_08, new Object[]{start, var8});
         }
      } else {
         try {
            qcOp = this.conditionOp(starting);
            condition = MapRDB.newCondition().is("_id", qcOp, start).build();
            this.documentStream = this.table.find(condition);
         } catch (DBException var7) {
            LOG.error(Errors.MAPR_JSON_ORIGIN_08.getMessage(), start, var7);
            throw new StageException(Errors.MAPR_JSON_ORIGIN_08, new Object[]{start, var7});
         }
      }

      return this.documentStream;
   }

   private QueryCondition.Op conditionOp(boolean starting) {
      return starting ? Op.GREATER_OR_EQUAL : Op.GREATER;
   }

   private String convertStartValueToBinary() throws OnRecordErrorException {
      try {
         switch (this.binaryColumnWidth) {
            case 2:
               return new String(this.b64.encode(Bytes.toBytes(Short.parseShort(this.conf.startValue))));
            case 4:
               return new String(this.b64.encode(Bytes.toBytes(Integer.parseInt(this.conf.startValue))));
            case 8:
               return new String(this.b64.encode(Bytes.toBytes(Long.parseLong(this.conf.startValue))));
            default:
               return new String(this.b64.encode(Bytes.toBytes(this.conf.startValue)));
         }
      } catch (NumberFormatException var2) {
         LOG.error(Errors.MAPR_JSON_ORIGIN_13.getMessage(), new Object[]{this.binaryColumnWidth, this.conf.startValue, var2});
         throw new OnRecordErrorException(Errors.MAPR_JSON_ORIGIN_13, new Object[]{this.binaryColumnWidth, this.conf.startValue, var2});
      }
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      try {
         if (this.documentStream != null) {
            this.documentStream.close();
            this.documentStream = null;
         }

         if (this.table != null) {
            this.table.close();
            this.table = null;
         }
      } catch (DBException var2) {
         LOG.error(Errors.MAPR_JSON_ORIGIN_09.getMessage(), this.conf.tableName, var2);
      }

   }
}
