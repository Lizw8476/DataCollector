package com.streamsets.datacollector.restapi.rbean.json.swagger;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.restapi.rbean.lang.RBean;
import com.streamsets.datacollector.restapi.rbean.lang.RBoolean;
import com.streamsets.datacollector.restapi.rbean.lang.RChar;
import com.streamsets.datacollector.restapi.rbean.lang.RDate;
import com.streamsets.datacollector.restapi.rbean.lang.RDatetime;
import com.streamsets.datacollector.restapi.rbean.lang.RDecimal;
import com.streamsets.datacollector.restapi.rbean.lang.RDouble;
import com.streamsets.datacollector.restapi.rbean.lang.REnum;
import com.streamsets.datacollector.restapi.rbean.lang.RLong;
import com.streamsets.datacollector.restapi.rbean.lang.RString;
import com.streamsets.datacollector.restapi.rbean.lang.RText;
import com.streamsets.datacollector.restapi.rbean.lang.RTime;
import io.swagger.converter.ModelConverter;
import io.swagger.converter.ModelConverterContext;
import io.swagger.jackson.ModelResolver;
import io.swagger.models.ComposedModel;
import io.swagger.models.Model;
import io.swagger.models.ModelImpl;
import io.swagger.models.properties.BooleanProperty;
import io.swagger.models.properties.DecimalProperty;
import io.swagger.models.properties.DoubleProperty;
import io.swagger.models.properties.LongProperty;
import io.swagger.models.properties.Property;
import io.swagger.models.properties.RefProperty;
import io.swagger.models.properties.StringProperty;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RJsonModelConverter extends ModelResolver {
   private static final Logger LOG = LoggerFactory.getLogger(RJsonModelConverter.class);
   public static final String DATA_VERSION = "dataVersion";
   public static final String READ_ONLY_SIGNATURE = "readOnlySignature";
   public static final String FAILED = "failed";
   public static final String MESSAGES = "messages";
   public static final List RBEAN_INTERNAL_FIELDS = ImmutableList.of("dataVersion", "readOnlySignature", "failed", "messages");

   public RJsonModelConverter(ObjectMapper mapper) {
      super(mapper);
   }

   public Property resolveProperty(Type type, ModelConverterContext context, Annotation[] annotations, Iterator chain) {
      JavaType jType = this._mapper.constructType(type);
      if (jType != null) {
         Class cls = jType.getRawClass();
         if (cls.equals(RString.class)) {
            return new StringProperty();
         } else if (cls.equals(RChar.class)) {
            return new StringProperty();
         } else if (cls.equals(RText.class)) {
            return new StringProperty();
         } else if (cls.equals(RDate.class)) {
            return new LongProperty();
         } else if (cls.equals(RDatetime.class)) {
            return new LongProperty();
         } else if (cls.equals(RTime.class)) {
            return new LongProperty();
         } else if (cls.equals(RLong.class)) {
            return new LongProperty();
         } else if (cls.equals(RBoolean.class)) {
            return new BooleanProperty();
         } else if (cls.equals(RDecimal.class)) {
            return new DecimalProperty();
         } else if (cls.equals(RDouble.class)) {
            return new DoubleProperty();
         } else if (cls.equals(REnum.class)) {
            Property property = new StringProperty();
            if (jType.containedTypeCount() > 0) {
               this._addEnumProps(jType.containedType(0).getRawClass(), (StringProperty)property);
            }

            return property;
         } else {
            if (RBean.class.isAssignableFrom(cls)) {
               Model innerModel = context.resolve(jType);
               List var10000 = RBEAN_INTERNAL_FIELDS;
               Map var10001 = innerModel.getProperties();
               Objects.requireNonNull(var10001);
               var10000.forEach(var10001::remove);
               if (innerModel instanceof ComposedModel) {
                  innerModel = ((ComposedModel)innerModel).getChild();
               }

               if (innerModel instanceof ModelImpl) {
                  ModelImpl mi = (ModelImpl)innerModel;
                  return new RefProperty(StringUtils.isNotEmpty(mi.getReference()) ? mi.getReference() : mi.getName());
               }
            }

            return ((ModelConverter)chain.next()).resolveProperty(type, context, annotations, chain);
         }
      } else {
         return null;
      }
   }

   public Model resolve(Type type, ModelConverterContext context, Iterator chain) {
      JavaType javaType = this._mapper.constructType(type);
      Model model = super.resolve(type, context, chain);
      if (javaType.isTypeOrSubTypeOf(RBean.class)) {
         List var10000 = RBEAN_INTERNAL_FIELDS;
         Map var10001 = model.getProperties();
         Objects.requireNonNull(var10001);
         var10000.forEach(var10001::remove);
      }

      return model;
   }
}
