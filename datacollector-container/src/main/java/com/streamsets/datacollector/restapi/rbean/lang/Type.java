package com.streamsets.datacollector.restapi.rbean.lang;

import com.google.common.collect.ImmutableSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public enum Type {
   RBOOLEAN(true, ImmutableSet.of(RBoolean.class)),
   RCHAR(true, ImmutableSet.of(RChar.class)),
   RDATE(true, ImmutableSet.of(RDate.class)),
   RDATETIME(true, ImmutableSet.of(RDatetime.class)),
   RDECIMAL(true, ImmutableSet.of(RDecimal.class)),
   RDOUBLE(true, ImmutableSet.of(RDouble.class)),
   RENUM(true, ImmutableSet.of(REnum.class)),
   RLONG(true, ImmutableSet.of(RLong.class)),
   RSTRING(true, ImmutableSet.of(RString.class)),
   RTEXT(true, ImmutableSet.of(RText.class)),
   RTIME(true, ImmutableSet.of(RTime.class)),
   RAW(false, ImmutableSet.of()),
   BEAN(true, ImmutableSet.of()),
   LIST(false, ImmutableSet.of()),
   MAP(false, ImmutableSet.of()),
   DYNAMIC(true, ImmutableSet.of());

   private static final Map CLASS_TYPE_CROSS_REF = new HashMap();
   private boolean rType;
   private final Set typeClasses;

   private Type(boolean rType, Set typeClasses) {
      this.typeClasses = typeClasses;
   }

   public boolean isRType() {
      return this.rType;
   }

   // $FF: synthetic method
   private static Type[] $values() {
      return new Type[]{RBOOLEAN, RCHAR, RDATE, RDATETIME, RDECIMAL, RDOUBLE, RENUM, RLONG, RSTRING, RTEXT, RTIME, RAW, BEAN, LIST, MAP, DYNAMIC};
   }

   static {
      Type[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         Type type = var0[var2];
         Iterator var4 = type.typeClasses.iterator();

         while(var4.hasNext()) {
            Class klass = (Class)var4.next();
            CLASS_TYPE_CROSS_REF.put(klass, type);
         }
      }

   }
}
