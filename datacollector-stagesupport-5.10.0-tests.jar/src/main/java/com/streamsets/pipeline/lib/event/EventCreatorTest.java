package com.streamsets.pipeline.lib.event;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FieldVisitor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

public class EventCreatorTest {
   Target.Context context;
   EventCreator creator;

   @Before
   public void setUp() {
      this.context = (Target.Context)Mockito.mock(Target.Context.class);
      Mockito.when(this.context.createEventRecord(ArgumentMatchers.anyString(), ArgumentMatchers.anyInt(), ArgumentMatchers.anyString())).thenReturn(new CustomEventRecordImpl());
      this.creator = (new EventCreator.Builder("custom-event", 1)).withRequiredField("A").withOptionalField("B").build();
   }

   @Test
   public void testCreateEvent() {
      EventRecord event = this.creator.create(this.context).with("A", "value").with("B", "value").create();
      Assert.assertNotNull(event);
      Assert.assertEquals(Type.MAP, event.get().getType());
      Map rootMap = event.get().getValueAsMap();
      Assert.assertTrue(rootMap.containsKey("A"));
      Assert.assertTrue(rootMap.containsKey("B"));
   }

   @Test(
      expected = IllegalStateException.class
   )
   public void testMissingRequiredField() {
      this.creator.create(this.context).with("B", "value").create();
   }

   @Test(
      expected = IllegalStateException.class
   )
   public void testUnknownField() {
      this.creator.create(this.context).with("A", "value").with("Z", "value").create();
   }

   @Test
   public void testWithStringMap() {
      Map map = new HashMap();
      map.put("A", "valueA");
      map.put("B", 2);
      map.put("C", 1.0);
      EventRecord event = this.creator.create(this.context).withStringMap("A", map).create();
      Assert.assertNotNull(event);
      Assert.assertEquals(Type.MAP, event.get().getType());
      Map rootMap = event.get().getValueAsMap();
      Assert.assertTrue(rootMap.containsKey("A"));
      Assert.assertEquals(Type.LIST_MAP, ((Field)rootMap.get("A")).getType());
      Map aMap = ((Field)rootMap.get("A")).getValueAsMap();
      Assert.assertNotNull(aMap);
      Assert.assertTrue(aMap.containsKey("A"));
      Field field = (Field)aMap.get("A");
      Assert.assertNotNull(field);
      Assert.assertEquals(Type.STRING, field.getType());
      Assert.assertEquals("valueA", field.getValueAsString());
      Assert.assertTrue(aMap.containsKey("B"));
      field = (Field)aMap.get("B");
      Assert.assertNotNull(field);
      Assert.assertEquals(Type.STRING, field.getType());
      Assert.assertEquals("2", field.getValueAsString());
      Assert.assertTrue(aMap.containsKey("C"));
      field = (Field)aMap.get("C");
      Assert.assertNotNull(field);
      Assert.assertEquals(Type.STRING, field.getType());
      Assert.assertEquals("1.0", field.getValueAsString());
   }

   public static class CustomEventRecordImpl implements EventRecord {
      private Field root;

      public Record.Header getHeader() {
         return null;
      }

      public Field get() {
         return this.root;
      }

      public Field set(Field field) {
         this.root = field;
         return this.root;
      }

      public Field get(String fieldPath) {
         return null;
      }

      public Field delete(String fieldPath) {
         return null;
      }

      public boolean has(String fieldPath) {
         return false;
      }

      public Set getFieldPaths() {
         return null;
      }

      public Set getEscapedFieldPaths() {
         return null;
      }

      public List getEscapedFieldPathsOrdered() {
         return null;
      }

      public Field set(String fieldPath, Field newField) {
         return null;
      }

      public Field set(String fieldPath, Field newField, boolean fillPath) {
         return null;
      }

      public void forEachField(FieldVisitor visitor) throws StageException {
      }

      public Record.Header setHeader(Record.Header header) {
         return null;
      }

      public String getEventType() {
         return null;
      }

      public String getEventVersion() {
         return null;
      }

      public String getEventCreationTimestamp() {
         return null;
      }
   }
}
