package com.streamsets.pipeline.lib.parser.net.netflow.v9;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class FlowSetTemplate {
   private final FlowKind templateKind;
   private final int templateId;
   private final List fieldTemplates = new ArrayList();
   private final int totalFieldsLength;

   public FlowSetTemplate(FlowKind templateKind, int templateId, List fieldTemplates) {
      this.templateKind = templateKind;
      this.templateId = templateId;
      int totalLength = 0;
      if (fieldTemplates != null) {
         this.fieldTemplates.addAll(fieldTemplates);

         NetflowV9FieldTemplate template;
         for(Iterator var5 = fieldTemplates.iterator(); var5.hasNext(); totalLength += template.getLength()) {
            template = (NetflowV9FieldTemplate)var5.next();
         }
      }

      this.totalFieldsLength = totalLength;
   }

   public int getTemplateId() {
      return this.templateId;
   }

   public List getFieldTemplates() {
      return this.fieldTemplates;
   }

   public int getTotalFieldsLength() {
      return this.totalFieldsLength;
   }
}
