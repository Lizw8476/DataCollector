package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.introspect.AnnotatedField;
import com.fasterxml.jackson.databind.introspect.AnnotatedMember;
import com.fasterxml.jackson.databind.introspect.AnnotatedMethod;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.fasterxml.jackson.databind.util.BeanUtil;
import com.streamsets.pipeline.api.ext.json.JsonIncluded;

public class JacksonJsonSieve extends JacksonAnnotationIntrospector {
   public boolean hasIgnoreMarker(AnnotatedMember member) {
      if (member instanceof AnnotatedField) {
         return member.getAnnotation(JsonIncluded.class) == null;
      } else if (member instanceof AnnotatedMethod) {
         AnnotatedMethod annotatedMethod = (AnnotatedMethod)member;
         String fieldName = BeanUtil.okNameForRegularGetter((AnnotatedMethod)member, member.getName(), true);
         if (annotatedMethod.getParameterCount() == 0) {
            fieldName = BeanUtil.okNameForRegularGetter(annotatedMethod, annotatedMethod.getName(), true);
            if (fieldName == null) {
               fieldName = BeanUtil.okNameForIsGetter(annotatedMethod, annotatedMethod.getName(), true);
            }
         } else {
            if (annotatedMethod.getParameterCount() != 1) {
               return true;
            }

            fieldName = BeanUtil.okNameForSetter(annotatedMethod, true);
         }

         if (fieldName == null) {
            return true;
         } else {
            try {
               member.getDeclaringClass().getDeclaredField(fieldName);
               return false;
            } catch (NoSuchFieldException var5) {
               return true;
            }
         }
      } else {
         return super.hasIgnoreMarker(member);
      }
   }
}
