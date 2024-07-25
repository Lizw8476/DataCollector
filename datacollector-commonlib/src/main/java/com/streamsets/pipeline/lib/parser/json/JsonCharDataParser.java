package com.streamsets.pipeline.lib.parser.json;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.JsonObjectReader;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonCharDataParser extends AbstractDataParser {
   private final ProtoConfigurableEntity.Context context;
   private final String readerId;
   private final int maxObjectLen;
   private final JsonObjectReader parser;
   private boolean eof;

   public JsonCharDataParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, Mode mode, int maxObjectLen) throws IOException {
      this.context = context;
      this.readerId = readerId;
      this.maxObjectLen = maxObjectLen;
      this.parser = ((ContextExtensions)context).createJsonObjectReader(reader, readerOffset, maxObjectLen, mode, Object.class);
   }

   public Record parse() throws IOException, DataParserException {
      Record record = null;
      long offset = this.parser.getReaderPosition();

      try {
         Object json = this.parser.read();
         if (json != JsonObjectReader.EOF) {
            record = this.createRecord(offset, json);
         } else {
            this.eof = true;
         }

         return record;
      } catch (ObjectLengthException var5) {
         throw new DataParserException(Errors.JSON_PARSER_02, new Object[]{this.readerId, offset, this.maxObjectLen});
      }
   }

   public Field parseAsField() throws IOException, DataParserException {
      long offset = this.parser.getReaderPosition();

      try {
         Object json = this.parser.read();
         return json != JsonObjectReader.EOF ? this.jsonToField(json, offset) : null;
      } catch (ObjectLengthException var4) {
         throw new DataParserException(Errors.JSON_PARSER_02, new Object[]{this.readerId, offset, this.maxObjectLen});
      }
   }

   protected Record createRecord(long offset, Object json) throws DataParserException {
      Record record = this.context.createRecord(this.readerId + "::" + offset);
      record.set(this.jsonToField(json, offset));
      return record;
   }

   protected Field jsonToField(Object json, long offset) throws DataParserException {
      Field field;
      if (json == null) {
         field = Field.create(Type.STRING, null);
      } else {
         Iterator var7;
         if (json instanceof List) {
            List jsonList = (List)json;
            List list = new ArrayList(jsonList.size());
            var7 = jsonList.iterator();

            while(var7.hasNext()) {
               Object element = var7.next();
               list.add(this.jsonToField(element, offset));
            }

            field = Field.create(list);
         } else if (json instanceof Map) {
            Map jsonMap = (Map)json;
            Map map = new LinkedHashMap();
            var7 = jsonMap.entrySet().iterator();

            while(var7.hasNext()) {
               Map.Entry entry = (Map.Entry)var7.next();
               map.put((String)entry.getKey(), this.jsonToField(entry.getValue(), offset));
            }

            field = Field.create(map);
         } else if (json instanceof String) {
            field = Field.create((String)json);
         } else if (json instanceof Boolean) {
            field = Field.create((Boolean)json);
         } else if (json instanceof Character) {
            field = Field.create((Character)json);
         } else if (json instanceof Byte) {
            field = Field.create((Byte)json);
         } else if (json instanceof Short) {
            field = Field.create((Short)json);
         } else if (json instanceof Integer) {
            field = Field.create((Integer)json);
         } else if (json instanceof Long) {
            field = Field.create((Long)json);
         } else if (json instanceof Float) {
            field = Field.create((Float)json);
         } else if (json instanceof Double) {
            field = Field.create((Double)json);
         } else if (json instanceof byte[]) {
            field = Field.create((byte[])json);
         } else if (json instanceof Date) {
            field = Field.createDate((Date)json);
         } else if (json instanceof BigDecimal) {
            field = Field.create((BigDecimal)json);
         } else {
            if (!(json instanceof BigInteger)) {
               throw new DataParserException(Errors.JSON_PARSER_01, new Object[]{this.readerId, offset, json.getClass().getSimpleName()});
            }

            field = Field.create(new BigDecimal((BigInteger)json));
         }
      }

      return field;
   }

   public String getOffset() {
      return this.eof ? String.valueOf(-1) : String.valueOf(this.parser.getReaderPosition());
   }

   public void close() throws IOException {
      this.parser.close();
   }
}
