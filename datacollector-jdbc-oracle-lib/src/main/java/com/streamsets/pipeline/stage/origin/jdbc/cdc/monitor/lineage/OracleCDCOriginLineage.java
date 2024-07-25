package com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.lineage;

import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueList;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueString;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OracleCDCOriginLineage {
   public static void publish(OracleCDCOriginRealm realm) {
      realm.getDatabaseCatalog().getDictionary().collection().forEach((index) -> {
         publish(realm, index.getCurrent());
      });
   }

   public static void publish(OracleCDCOriginRealm realm, TableObject tableObject) {
      LineageEvent event = realm.getContext().createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.JDBC.name());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, realm.getInfo().getLabel());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, realm.getConfiguration().hikari.getConnectionURL());
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.TABLE.getLabel());
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), DatabaseVendor.ORACLE.name());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), tableObject.getSchema());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), tableObject.getName());
      event.setProperties(props);
      List columnsList = new ArrayList();
      tableObject.getColumnsNames().forEach((columnName, tableColumn) -> {
         Map prop = new HashMap();
         prop.put(LineageEventKeyType.FIELD_NAME.getLabel(), new ExtendedPropertyValueString(columnName));
         prop.put(LineageEventKeyType.FIELD_TYPE.getLabel(), new ExtendedPropertyValueString(tableColumn.getType()));
         columnsList.add(prop);
      });
      Map extendedProperties = new HashMap();
      extendedProperties.put(LineageEventKeyType.FIELDS.getLabel(), new ExtendedPropertyValueList(columnsList));
      event.setExtendedProperties(extendedProperties);
      realm.getContext().publishLineageEvent(event);
   }
}
