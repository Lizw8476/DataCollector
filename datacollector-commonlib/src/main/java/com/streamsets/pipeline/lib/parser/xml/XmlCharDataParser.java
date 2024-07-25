package com.streamsets.pipeline.lib.parser.xml;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.xml.OverrunStreamingXmlParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.stream.XMLStreamException;

public class XmlCharDataParser extends AbstractDataParser {
   private static final Pattern INDEX_PATTERN = Pattern.compile("((.*)/\\S+)(\\[\\d+\\]).*");
   private static final Pattern VALUE_PATTERN = Pattern.compile("'?(\\S+\\[\\d+\\])?'?/value$");
   private static final Pattern ATTR_PATTERN = Pattern.compile("'?(\\S+\\[\\d+\\])?'?/'attr\\|(\\S+)'");
   public static final String REMOVE_FIELD_PATH_SINGLE_QUOTE_PATTERN = "'?([^']*)'?(\\[\\d+\\])?";
   public static final String RECORD_ATTRIBUTE_NAMESPACE_PREFIX = "xmlns:";
   private final ProtoConfigurableEntity.Context context;
   private final String readerId;
   private final int maxObjectLen;
   private final OverrunStreamingXmlParser parser;
   private final boolean includeXpath;
   private long readerOffset;

   public XmlCharDataParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, String recordElement, boolean includeXpath, Map namespaces, int maxObjectLen, boolean useFieldAttributesInsteadOfFields, boolean preserveRootElement) throws IOException {
      this.context = context;
      this.readerId = readerId;
      this.readerOffset = readerOffset;
      this.maxObjectLen = maxObjectLen;
      this.includeXpath = includeXpath;

      try {
         this.parser = new OverrunStreamingXmlParser(reader, recordElement, namespaces, readerOffset, maxObjectLen, useFieldAttributesInsteadOfFields, preserveRootElement);
      } catch (XMLStreamException var13) {
         throw new IOException(var13);
      }
   }

   public Record parse() throws IOException, DataParserException {
      Record record = null;
      long offset = -1L;

      try {
         offset = this.getOffsetAsLong();
         Field field = this.parser.read();
         this.readerOffset = -1L;
         if (field != null) {
            record = this.createRecord(offset, field);
         }

         return record;
      } catch (OverrunException var5) {
         throw new DataParserException(Errors.XML_PARSER_02, new Object[]{this.readerId, offset, this.maxObjectLen});
      } catch (XMLStreamException var6) {
         throw new DataParserException(Errors.XML_PARSER_03, new Object[]{var6});
      }
   }

   protected Record createRecord(long offset, Field field) throws DataParserException {
      Record record = this.context.createRecord(this.readerId + "::" + offset);
      record.set(field);
      if (this.includeXpath) {
         this.setFieldXpathAttributes(record);
      }

      return record;
   }

   private void setFieldXpathAttributes(Record record) {
      Iterator var2 = record.getEscapedFieldPaths().iterator();

      while(var2.hasNext()) {
         String path = (String)var2.next();
         if (record.get(path).getType() != Type.LIST && record.get(path).getType() != Type.LIST_MAP && record.get(path).getType() != Type.MAP) {
            Matcher matcher = VALUE_PATTERN.matcher(path);
            Field field = record.get(path);
            String xpath = null;
            String fieldPath;
            if (matcher.matches()) {
               fieldPath = removeSingleQuotesFromFieldPath(matcher.group(1));
               xpath = this.toXpath(fieldPath, record);
            } else {
               matcher = ATTR_PATTERN.matcher(path);
               if (matcher.matches()) {
                  fieldPath = removeSingleQuotesFromFieldPath(matcher.group(1));
                  String attribute = matcher.group(2);
                  xpath = this.toXpath(fieldPath, record) + "/@" + attribute;
               }
            }

            if (!Strings.isNullOrEmpty(xpath)) {
               field.setAttribute("xpath", xpath);
            }
         }
      }

      Record.Header header = record.getHeader();
      Iterator var10 = this.parser.getNamespaceUriToPrefixMappings().entrySet().iterator();

      while(var10.hasNext()) {
         Map.Entry nsEntry = (Map.Entry)var10.next();
         header.setAttribute("xmlns:" + (String)nsEntry.getValue(), (String)nsEntry.getKey());
      }

   }

   private static String removeSingleQuotesFromFieldPath(String fieldPath) {
      return Strings.isNullOrEmpty(fieldPath) ? fieldPath : fieldPath.replaceAll("'?([^']*)'?(\\[\\d+\\])?", "$1$2");
   }

   private String toXpath(String fieldPath, Record record) {
      if (fieldPath == null) {
         fieldPath = "";
      }

      String xpath = fieldPath;
      List matchResults = new ArrayList();

      String parentPath;
      for(Matcher matcher = INDEX_PATTERN.matcher(fieldPath); matcher.matches(); matcher = INDEX_PATTERN.matcher(parentPath)) {
         MatchResult matchResult = matcher.toMatchResult();
         matchResults.add(matchResult);
         parentPath = matchResult.group(2);
      }

      Iterator var10 = matchResults.iterator();

      while(var10.hasNext()) {
         MatchResult matchResult = (MatchResult)var10.next();
         String currentPath = matchResult.group(1);
         String fieldIndex = matchResult.group(3);
         if (record.get(currentPath).getValueAsList().size() == 1) {
            xpath = xpath.replace(currentPath + fieldIndex, currentPath);
         }
      }

      return this.addXPathPrefix(xpath);
   }

   private String addXPathPrefix(String xpath) {
      String prefix = this.parser.getLastParsedFieldXpathPrefix();
      if (this.parser.isPreserveRootElement() && !prefix.isEmpty()) {
         String[] parts = prefix.split("/");
         prefix = parts.length > 2 ? String.join("/", (CharSequence[])Arrays.copyOfRange(parts, 0, parts.length - 1)) : "";
      }

      return prefix.concat(xpath);
   }

   public String getOffset() throws DataParserException {
      return String.valueOf(this.getOffsetAsLong());
   }

   private long getOffsetAsLong() throws DataParserException {
      try {
         return this.readerOffset > -1L ? this.readerOffset : this.parser.getReaderPosition();
      } catch (XMLStreamException var2) {
         throw new DataParserException(Errors.XML_PARSER_01, new Object[]{var2.toString(), var2});
      }
   }

   public void close() throws IOException {
      this.parser.close();
   }
}
