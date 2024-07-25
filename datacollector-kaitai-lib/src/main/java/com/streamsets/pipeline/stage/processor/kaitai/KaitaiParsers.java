package com.streamsets.pipeline.stage.processor.kaitai;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.processor.kaitai.exception.KaitaiCompilerException;
import com.streamsets.pipeline.stage.processor.kaitai.exception.KaitaiParserException;
import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

public class KaitaiParsers {
   private static final ConcurrentMap kaitaiParserMap = new ConcurrentHashMap();

   private KaitaiParsers() {
   }

   public static KaitaiParser getKaitaiParser(File ksyFile) {
      return (KaitaiParser)kaitaiParserMap.computeIfAbsent(ksyFile.getAbsolutePath(), (k) -> {
         try {
            return generateParserClass(new File(k));
         } catch (KaitaiParserException var2) {
            throw new StageException(var2.getErrorCode(), new Object[]{var2, var2.getErrorMessage()});
         }
      });
   }

   private static KaitaiParser generateParserClass(File ksyFile) throws KaitaiParserException {
      KsyCompiler ksyCompiler = new KsyCompiler(ksyFile.getAbsolutePath());
      String fullClassName = null;

      try {
         fullClassName = ksyCompiler.compile();
      } catch (KaitaiCompilerException var9) {
         throw new KaitaiParserException(var9.getErrorCode(), var9, new Object[]{var9.getErrorMessage()});
      }

      URL[] cp;
      try {
         cp = new URL[]{Utils.SYSTEM_TEMP_FOLDER.toURI().toURL()};
      } catch (MalformedURLException var8) {
         throw new KaitaiParserException(Errors.KAITAI_05, var8, new Object[]{Utils.SYSTEM_TEMP_FOLDER.getAbsolutePath()});
      }

      ClassLoader kaitaiClassLoader = new KaitaiClassLoader(cp, KaitaiParsers.class.getClassLoader());
      Class kaitaiParserClass = null;

      try {
         kaitaiParserClass = kaitaiClassLoader.loadClass(fullClassName);
      } catch (ClassNotFoundException var7) {
         throw new KaitaiParserException(Errors.KAITAI_07, var7, new Object[]{fullClassName});
      }

      return new KaitaiParser(kaitaiParserClass);
   }

   public static Set getAllKsyFiles() {
      return ImmutableSet.copyOf(kaitaiParserMap.keySet());
   }

   public static Set getAllParsers() {
      return (Set)kaitaiParserMap.values().stream().map((kp) -> {
         return kp.kaitaiParserClass;
      }).collect(Collectors.toSet());
   }
}
