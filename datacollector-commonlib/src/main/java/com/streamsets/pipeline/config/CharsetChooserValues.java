package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.ChooserValues;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CharsetChooserValues implements ChooserValues {
   private static final Logger LOG = LoggerFactory.getLogger(CharsetChooserValues.class);
   private static final List ALL_CHARSETS;
   private List charsets;

   public CharsetChooserValues() {
      this(null);
   }

   protected CharsetChooserValues(Filter filter) {
      if (filter == null) {
         this.charsets = ALL_CHARSETS;
      } else {
         this.charsets = new ArrayList(ALL_CHARSETS.size());
         Iterator var2 = ALL_CHARSETS.iterator();

         while(var2.hasNext()) {
            String name = (String)var2.next();
            if (filter.accept(Charset.forName(name))) {
               this.charsets.add(name);
            }
         }
      }

   }

   public String getResourceBundle() {
      return null;
   }

   public List getValues() {
      return this.charsets;
   }

   public List getLabels() {
      return this.charsets;
   }

   static {
      Set set = new LinkedHashSet();
      set.add("UTF-8");
      set.add("US-ASCII");
      set.add("UTF-16");
      set.add("ISO-8859-1");
      set.add("IBM-500");
      set.add("GBK");
      Iterator it = set.iterator();

      while(it.hasNext()) {
         String cs = (String)it.next();
         if (!Charset.isSupported(cs)) {
            it.remove();
            LOG.warn("Charset '{}' is not supported", cs);
         }
      }

      Iterator var4 = Charset.availableCharsets().entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         set.add((String)entry.getKey());
      }

      ALL_CHARSETS = Collections.unmodifiableList(new ArrayList(set));
   }

   protected interface Filter {
      boolean accept(Charset var1);
   }
}
