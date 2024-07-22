package _ss_com.google.protobuf;

import java.util.List;

public interface TypeOrBuilder extends MessageOrBuilder {
   String getName();

   ByteString getNameBytes();

   List getFieldsList();

   Field getFields(int var1);

   int getFieldsCount();

   List getFieldsOrBuilderList();

   FieldOrBuilder getFieldsOrBuilder(int var1);

   List getOneofsList();

   int getOneofsCount();

   String getOneofs(int var1);

   ByteString getOneofsBytes(int var1);

   List getOptionsList();

   Option getOptions(int var1);

   int getOptionsCount();

   List getOptionsOrBuilderList();

   OptionOrBuilder getOptionsOrBuilder(int var1);

   boolean hasSourceContext();

   SourceContext getSourceContext();

   SourceContextOrBuilder getSourceContextOrBuilder();

   int getSyntaxValue();

   Syntax getSyntax();
}
