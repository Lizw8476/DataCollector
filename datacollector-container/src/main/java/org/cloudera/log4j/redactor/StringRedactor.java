package org.cloudera.log4j.redactor;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.h2.bnf.Rule;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StringRedactor {
   private RedactionPolicy policy;

   private StringRedactor() {
   }

   public static StringRedactor createFromJsonFile(String fileName) throws IOException {
      StringRedactor sr = new StringRedactor();
      if (fileName == null) {
         sr.policy = StringRedactor.RedactionPolicy.emptyRedactionPolicy();
         return sr;
      } else {
         File file = new File(fileName);
         if (file.exists() && file.length() == 0L) {
            sr.policy = StringRedactor.RedactionPolicy.emptyRedactionPolicy();
            return sr;
         } else {
            ObjectMapper mapper = new ObjectMapper();
            RedactionPolicy policy = (RedactionPolicy)mapper.readValue(file, RedactionPolicy.class);
            policy.postProcess();
            sr.policy = policy;
            return sr;
         }
      }
   }

   public static StringRedactor createFromJsonString(String json) throws IOException {
      StringRedactor sr = new StringRedactor();
      if (json != null && !json.isEmpty()) {
         ObjectMapper mapper = new ObjectMapper();
         RedactionPolicy policy = (RedactionPolicy)mapper.readValue(json, RedactionPolicy.class);
         policy.postProcess();
         sr.policy = policy;
         return sr;
      } else {
         sr.policy = StringRedactor.RedactionPolicy.emptyRedactionPolicy();
         return sr;
      }
   }

   public static StringRedactor createEmpty() {
      StringRedactor sr = new StringRedactor();
      sr.policy = StringRedactor.RedactionPolicy.emptyRedactionPolicy();
      return sr;
   }

   public String redact(String msg) {
      return this.policy.redact(msg);
   }

   private static class RedactionPolicy {
      private int version = -1;
      private List<RedactionRule> rules;

      private static RedactionPolicy emptyRedactionPolicy() {
         RedactionPolicy policy = new RedactionPolicy();
         policy.version = 1;
         policy.rules = new ArrayList();
         return policy;
      }

      public void setVersion(int version) {
         this.version = version;
      }

      public void setRules(List<RedactionRule> rules) {
         this.rules = rules;
      }

      private void postProcess() throws JsonMappingException {
         if (this.version == -1) {
            throw new JsonMappingException("No version specified.");
         } else if (this.version != 1) {
            throw new JsonMappingException("Unknown version " + this.version);
         } else {
            Iterator var1 = this.rules.iterator();

            while(var1.hasNext()) {
               RedactionRule rule = (RedactionRule)var1.next();
               rule.postProcess();
            }

         }
      }

      private String redact(String msg) {
         if (msg == null) {
            return null;
         } else {
            boolean matched = false;
            Iterator var4 = this.rules.iterator();

            while(var4.hasNext()) {
               RedactionRule rule = (RedactionRule)var4.next();
               if (rule.matchesTrigger(msg)) {
                  Matcher m = (Matcher)rule.matcherTL.get();
                  m.reset(msg);
                  if (m.find()) {
                     msg = m.replaceAll(rule.replace);
                     matched = true;
                  }
               }
            }

            return matched ? msg : msg;
         }
      }
   }

   private static class RedactionRule {
      private String description;
      private boolean caseSensitive = true;
      private String trigger;
      private String search;
      private String replace;
      private Pattern pattern;
      private ThreadLocal<Matcher> matcherTL;

      public void setDescription(String description) {
         this.description = description;
      }

      public void setCaseSensitive(boolean caseSensitive) {
         this.caseSensitive = caseSensitive;
      }

      public void setTrigger(String trigger) {
         this.trigger = trigger;
      }

      public void setSearch(String search) {
         this.search = search;
         Pattern thrownAway = Pattern.compile(search);
      }

      public void setReplace(String replace) {
         this.replace = replace;
      }

      private void postProcess() throws JsonMappingException {
         if (this.search != null && !this.search.isEmpty()) {
            if (this.replace != null && !this.replace.isEmpty()) {
               if (this.caseSensitive) {
                  this.pattern = Pattern.compile(this.search);
               } else {
                  this.pattern = Pattern.compile(this.search, 2);
               }

               this.matcherTL = new ThreadLocal<Matcher>() {
                  protected Matcher initialValue() {
                     return RedactionRule.this.pattern.matcher("");
                  }
               };

               try {
                  String sampleString = "Hello, world";
                  Matcher m = this.pattern.matcher(sampleString);
                  m.replaceAll(this.replace);
               } catch (Exception var3) {
                  throw new JsonMappingException("The replacement text \"" + this.replace + "\" is invalid", var3);
               }
            } else {
               throw new JsonMappingException("The replacement text cannot be empty.");
            }
         } else {
            throw new JsonMappingException("The search regular expression cannot be empty.");
         }
      }

      private boolean matchesTrigger(String msg) {
         if (this.trigger != null && !this.trigger.isEmpty()) {
            if (this.caseSensitive) {
               return msg.contains(this.trigger);
            } else {
               int len = this.trigger.length();
               int max = msg.length() - len;

               for(int i = 0; i <= max; ++i) {
                  if (msg.regionMatches(true, i, this.trigger, 0, len)) {
                     return true;
                  }
               }

               return false;
            }
         } else {
            return true;
         }
      }
   }
}
