package com.streamsets.pipeline.stage.processor.kaitai;

import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.stage.processor.kaitai.exception.KaitaiParserException;
import io.kaitai.struct.ByteBufferKaitaiStream;
import io.kaitai.struct.KaitaiStream;
import io.kaitai.struct.KaitaiStruct;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;

public class KaitaiParser {
   public static final String READ_METHOD = "_read";
   private static final JsonMapper MAPPER = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapperForKaitai");
   Class kaitaiParserClass;
   Constructor kaitaiParserConstructor;

   public KaitaiParser(Class kaitaiParserClass) throws KaitaiParserException {
      this.kaitaiParserClass = kaitaiParserClass;

      try {
         this.kaitaiParserConstructor = kaitaiParserClass.getConstructor(KaitaiStream.class);
      } catch (NoSuchMethodException var3) {
         throw new KaitaiParserException(Errors.KAITAI_06, var3, new Object[]{kaitaiParserClass.getName()});
      }
   }

   public LinkedHashMap parse(byte[] bytes) throws KaitaiParserException {
      ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
      KaitaiStream ks = new ByteBufferKaitaiStream(byteBuffer);

      try {
         KaitaiStruct kaitaiParser = (KaitaiStruct)this.kaitaiParserConstructor.newInstance(ks);
         Method readMethod = kaitaiParser.getClass().getMethod("_read");
         readMethod.invoke(kaitaiParser);
         return (LinkedHashMap)MAPPER.convertValue(kaitaiParser, LinkedHashMap.class);
      } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException | InstantiationException var6) {
         throw new KaitaiParserException(Errors.KAITAI_04, var6, new Object[]{var6.getMessage()});
      }
   }
}
