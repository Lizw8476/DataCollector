package com.streamsets.pipeline.stage.processor.xmlparser;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.xml.xpath.XPathValidatorUtil;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehaviorChooserValues;
import java.nio.charset.Charset;
import java.nio.charset.UnsupportedCharsetException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang.StringUtils;

public class XmlParserConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Parse",
      description = "String field that contains a XML document",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldPathToParse;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "XML"
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String charset = "UTF-8";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Control Characters",
      description = "Use only if required as it impacts reading performance",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "XML"
   )
   public boolean removeCtrlChars = false;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Delimiter Element",
      defaultValue = "",
      description = "XML element that acts as a record delimiter.  This may be an element name, with elements having that local name directly under the root as records.  Or, it can be a simplified XPath expression (see docs), with elements matching the XPath expression as records.  Leaving it blank will treat the whole XML document as one record.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public String xmlRecordElement = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Include Field XPaths",
      defaultValue = "false",
      description = "Include XPath expressions that indicate the path to the input node that was parsed to create each field.  If enabled, each field will receive an attribute named \"xpath\" whose value is the XPath expression.  Any namespace prefixes will be mapped to the full URI via new xmlns:* attributes in the record header.",
      displayPosition = 43,
      displayMode = DisplayMode.ADVANCED,
      group = "XML"
   )
   public boolean includeFieldXpathAttributes = false;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Namespaces",
      description = "Namespace context to use if the delimiter is an XPath expression.  This should map namespace prefixes to URIs.  Any namespace prefix that is used in the record separator expression must be defined here.",
      defaultValue = "{}",
      displayPosition = 45,
      displayMode = DisplayMode.ADVANCED,
      group = "XML"
   )
   public Map xPathNamespaceContext = new HashMap();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Output Field Attributes",
      description = "Generate field attributes in output record for XML namespace declarations, and XML attributes.  Without this option, they will continue to be output as individual fields (separate from the element value).",
      defaultValue = "false",
      displayPosition = 48,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   public boolean outputFieldAttributes = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Target Field",
      description = "Name of the field to set the parsed XML data to",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "XML"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String parsedFieldPath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values produced by the parser",
      defaultValue = "FIRST_ONLY",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "XML"
   )
   @ValueChooserModel(MultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;

   public XmlParserConfig() {
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
   }

   public boolean init(Stage.Context context, List issues) {
      boolean valid = true;

      try {
         Charset.forName(this.charset);
      } catch (UnsupportedCharsetException var6) {
         issues.add(context.createConfigIssue("XML", "charset", DataFormatErrors.DATA_FORMAT_05, new Object[]{this.charset}));
         valid = false;
      }

      if (StringUtils.isNotBlank(this.xmlRecordElement)) {
         String invalidXPathError = XPathValidatorUtil.getXPathValidationError(this.xmlRecordElement);
         if (StringUtils.isNotBlank(invalidXPathError)) {
            issues.add(context.createConfigIssue(Groups.XML.name(), "xmlRecordElement", DataFormatErrors.DATA_FORMAT_03, new Object[]{this.xmlRecordElement, invalidXPathError}));
            valid = false;
         } else {
            Set nsPrefixes = XPathValidatorUtil.getNamespacePrefixes(this.xmlRecordElement);
            nsPrefixes.removeAll(this.xPathNamespaceContext.keySet());
            if (!nsPrefixes.isEmpty()) {
               issues.add(context.createConfigIssue(Groups.XML.name(), "xPathNamespaceContext", DataFormatErrors.DATA_FORMAT_304, new Object[]{StringUtils.join(nsPrefixes, ", ")}));
               valid = false;
            }
         }
      }

      return valid;
   }

   public DataParserFactory getParserFactory(Stage.Context context) {
      DataParserFactoryBuilder builder = new DataParserFactoryBuilder(context, DataFormat.XML.getParserFormat());

      try {
         builder.setCharset(Charset.forName(this.charset));
      } catch (UnsupportedCharsetException var4) {
         throw new RuntimeException("It should not happen: " + var4.toString(), var4);
      }

      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setRemoveCtrlChars(this.removeCtrlChars)).setMaxDataLen(-1)).setConfig("xml.record.element", this.xmlRecordElement)).setConfig("xml.include.fieldxpaths", this.includeFieldXpathAttributes)).setConfig("xml.record.element.xPathNamespaces", this.xPathNamespaceContext)).setConfig("xml.useFieldAttributes", this.outputFieldAttributes);
      return builder.build();
   }
}
