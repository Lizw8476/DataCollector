package com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.dictionary;

import com.google.common.io.CharStreams;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.exception.GrokCompilationException;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.util.Grok;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GrokDictionary {
   private static final Logger logger = LoggerFactory.getLogger(GrokDictionary.class);
   private final Map regexDictionary = new HashMap();
   private boolean ready = false;

   public int getDictionarySize() {
      return this.regexDictionary.size();
   }

   public Map getRegexDictionary() {
      return new HashMap(this.regexDictionary);
   }

   public void bind() {
      this.digestExpressions();
      this.ready = this.regexDictionary.size() > 0;
   }

   private void throwErrorIfDictionaryIsNotReady() {
      if (!this.ready) {
         throw new IllegalStateException("Dictionary is empty. Please add at least one dictionary and then invoke the bind() method.");
      }
   }

   public Grok compileExpression(String expression) {
      this.throwErrorIfDictionaryIsNotReady();
      String digestedExpression = this.digestExpressionAux(expression);
      logger.debug("Digested [" + expression + "] into [" + digestedExpression + "] before compilation");
      return new Grok(Pattern.compile(digestedExpression));
   }

   private void digestExpressions() {
      boolean wasModified = true;

      while(true) {
         while(wasModified) {
            wasModified = false;
            Iterator var2 = this.regexDictionary.entrySet().iterator();

            while(var2.hasNext()) {
               Map.Entry entry = (Map.Entry)var2.next();
               String originalExpression = (String)entry.getValue();
               String digestedExpression = this.digestExpressionAux(originalExpression);
               wasModified = !originalExpression.equals(digestedExpression);
               if (wasModified) {
                  entry.setValue(digestedExpression);
                  break;
               }
            }
         }

         return;
      }
   }

   public String digestExpression(String originalExpression) {
      this.throwErrorIfDictionaryIsNotReady();
      return this.digestExpressionAux(originalExpression);
   }

   private String digestExpressionAux(String originalExpression) {
      String PATTERN_START = "%{";
      String PATTERN_STOP = "}";
      boolean PATTERN_DELIMITER = true;

      while(true) {
         int PATTERN_START_INDEX = originalExpression.indexOf("%{");
         int PATTERN_STOP_INDEX = originalExpression.indexOf("}", PATTERN_START_INDEX + "%{".length());
         if (PATTERN_START_INDEX < 0 || PATTERN_STOP_INDEX < 0) {
            break;
         }

         String grokPattern = originalExpression.substring(PATTERN_START_INDEX + "%{".length(), PATTERN_STOP_INDEX);
         int PATTERN_DELIMITER_INDEX = grokPattern.indexOf(58);
         String regexName = grokPattern;
         String groupName = null;
         if (PATTERN_DELIMITER_INDEX >= 0) {
            regexName = grokPattern.substring(0, PATTERN_DELIMITER_INDEX);
            groupName = grokPattern.substring(PATTERN_DELIMITER_INDEX + 1, grokPattern.length());
         }

         String dictionaryValue = (String)this.regexDictionary.get(regexName);
         if (dictionaryValue == null) {
            throw new GrokCompilationException("Missing value for regex name : " + regexName);
         }

         if (dictionaryValue.contains("%{")) {
            break;
         }

         String replacement = dictionaryValue;
         if (null != groupName) {
            replacement = "(?<" + groupName + ">" + dictionaryValue + ")";
         }

         originalExpression = (new StringBuilder(originalExpression)).replace(PATTERN_START_INDEX, PATTERN_STOP_INDEX + "}".length(), replacement).toString();
      }

      return originalExpression;
   }

   public void addDictionary(File file) {
      try {
         this.addDictionaryAux(file);
      } catch (IOException var3) {
         throw new GrokCompilationException(var3);
      }
   }

   public void addDictionary(InputStream inputStream) {
      try {
         this.addDictionaryAux((Reader)(new InputStreamReader(inputStream, "UTF-8")));
      } catch (IOException var3) {
         throw new GrokCompilationException(var3);
      }
   }

   private void addDictionaryAux(File file) throws IOException {
      if (!file.exists()) {
         throw new GrokCompilationException("The path specfied could not be found: " + file);
      } else if (!file.canRead()) {
         throw new GrokCompilationException("The path specified is not readable" + file);
      } else {
         if (file.isDirectory()) {
            File[] children = file.listFiles();
            File[] var3 = children;
            int var4 = children.length;

            for(int var5 = 0; var5 < var4; ++var5) {
               File child = var3[var5];
               this.addDictionaryAux(child);
            }
         } else {
            Reader reader = new InputStreamReader(new FileInputStream(file), "UTF-8");

            try {
               this.addDictionaryAux((Reader)reader);
            } finally {
               IOUtils.closeQuietly(reader);
            }
         }

      }
   }

   public void addDictionary(Reader reader) {
      try {
         this.addDictionaryAux(reader);
      } catch (IOException var6) {
         throw new GrokCompilationException(var6);
      } finally {
         IOUtils.closeQuietly(reader);
      }

   }

   private void addDictionaryAux(Reader reader) throws IOException {
      Iterator var2 = CharStreams.readLines(reader).iterator();

      while(var2.hasNext()) {
         String currentFileLine = (String)var2.next();
         String currentLine = currentFileLine.trim();
         if (currentLine.length() != 0 && !currentLine.startsWith("#")) {
            int entryDelimiterPosition = currentLine.indexOf(" ");
            if (entryDelimiterPosition < 0) {
               throw new GrokCompilationException("Dictionary entry (name and value) must be space-delimited: " + currentLine);
            }

            if (entryDelimiterPosition == 0) {
               throw new GrokCompilationException("Dictionary entry must contain a name. " + currentLine);
            }

            String dictionaryEntryName = currentLine.substring(0, entryDelimiterPosition);
            String dictionaryEntryValue = currentLine.substring(entryDelimiterPosition + 1, currentLine.length()).trim();
            if (dictionaryEntryValue.length() == 0) {
               throw new GrokCompilationException("Dictionary entry must contain a value: " + currentLine);
            }

            this.regexDictionary.put(dictionaryEntryName, dictionaryEntryValue);
         }
      }

   }
}
