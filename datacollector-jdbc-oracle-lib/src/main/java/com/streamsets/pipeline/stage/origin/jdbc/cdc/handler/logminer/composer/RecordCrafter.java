package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.composer;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RecordLabel;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.MissingColumnValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.NullColumnValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RecordDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.SupplementalDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.UnsupportedColumnValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.ComposerFleet;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.ComposerVessel;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.DecoderBag;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.RecordDescriptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Rosetta;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ColumnSupport;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MeinongClass;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.ColumnMode;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleColumnType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.PseudoColumn;
import java.sql.JDBCType;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public abstract class RecordCrafter implements RecordComposer {
   private final OracleCDCOriginRealm realm;
   protected final AtomicLong ordinal = new AtomicLong();

   public RecordCrafter(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public RecordDescriptor compose(Rosetta rosetta) {
      RecordDescriptor descriptor = new RecordDescriptor();
      Record record = this.getRealm().getContext().createRecord(Long.toString(this.getRealm().getDataHandler().getRecordId().incrementAndGet()));
      this.composeTableSpecification(record, rosetta);
      this.composePrimaryKeySpecification(record, rosetta);
      this.composeNumericColumnsDigitsStructure(record, rosetta);
      this.composeChangeControlValues(record, rosetta);
      this.composeRedoStatement(record, rosetta);
      this.composeUndoStatement(record, rosetta);
      if (this.getRealm().getConfiguration().data.parseRedo) {
         if (this.oldValuesSemanticsSupports(rosetta.getLogMinerRecord().getRow().getOperationCode())) {
            this.composeOldValues(record, rosetta, descriptor);
         }

         if (this.newValuesSemanticsSupports(rosetta.getLogMinerRecord().getRow().getOperationCode())) {
            this.composeNewValues(record, rosetta, descriptor);
         }
      }

      descriptor.setRecord(record);
      return descriptor;
   }

   protected abstract void composeTableSpecification(Record var1, Rosetta var2);

   protected abstract void composePrimaryKeySpecification(Record var1, Rosetta var2);

   protected abstract void composeNumericColumnsDigitsStructure(Record var1, Rosetta var2);

   protected void composeNumericColumnsDigitsStructure(Rosetta rosetta, TableColumn tableColumn, String column, Field field) {
      switch (this.getRealm().getConfiguration().data.sendNumericColumnsDigitsStructure) {
         case BODY:
         case BOTH:
            if (tableColumn.getVariety().jdbc != null && (tableColumn.getVariety().jdbc == JDBCType.DECIMAL || tableColumn.getVariety().jdbc == JDBCType.NUMERIC)) {
               this.buildBodyNumericColumnsDigitsStructure(rosetta, column, field);
            }
         case HEADER:
         case OMIT:
            return;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0052, new Object[0]);
      }
   }

   protected void composeColumnsPresenceAnnotations(Rosetta rosetta, TableColumn tableColumn, String column, DecoderBag bag, Field field) {
      if (this.getRealm().getConfiguration().data.annotateColumnsAvailability) {
         field.setAttribute(RecordLabel.Body.Attribute.SUPPORT.attribute, bag.support.caption);
         field.setAttribute(RecordLabel.Body.Attribute.PRESENCE.attribute, bag.meinong.caption);
      }

   }

   protected abstract void composeChangeControlValues(Record var1, Rosetta var2);

   protected abstract void composeRedoStatement(Record var1, Rosetta var2);

   protected abstract void composeUndoStatement(Record var1, Rosetta var2);

   protected abstract void composeOldValues(Record var1, Rosetta var2, RecordDescriptor var3);

   protected abstract void composeNewValues(Record var1, Rosetta var2, RecordDescriptor var3);

   protected abstract boolean oldValuesSemanticsSupports(Short var1);

   protected abstract boolean newValuesSemanticsSupports(Short var1);

   protected abstract Map buildHeaderTableSpecification(Rosetta var1);

   protected abstract Map buildBodyTableSpecification(Rosetta var1);

   protected abstract Map buildHeaderPrimaryKeySpecification(Rosetta var1);

   protected abstract Map buildBodyPrimaryKeySpecification(Rosetta var1);

   protected abstract Map buildHeaderNumericColumnsDigitsStructure(Rosetta var1);

   protected abstract void buildBodyNumericColumnsDigitsStructure(Rosetta var1, String var2, Field var3);

   protected abstract Map buildBodyNumericColumnsDigitsStructure(Rosetta var1);

   protected abstract Map buildHeaderChangeControlValues(Rosetta var1);

   protected abstract Map buildBodyChangeControlValues(Rosetta var1);

   protected abstract Map buildHeaderRedoStatement(Rosetta var1);

   protected abstract Map buildBodyRedoStatement(Rosetta var1);

   protected abstract Map buildHeaderUndoStatement(Rosetta var1);

   protected abstract Map buildBodyUndoStatement(Rosetta var1);

   protected ComposerFleet buildValues(Rosetta rosetta, Map bagsReal, Map bagsVirtual, RecordDataValues sendRaw, RecordDataValues sendHex, RecordDataValues sendField, SupplementalDataValues sendKey) {
      ComposerFleet fleet = new ComposerFleet();
      fleet.setVesselReal(this.buildVessel(ColumnMode.REAL, rosetta, bagsReal, sendRaw, sendHex, sendField, sendKey));
      fleet.setVesselVirtual(this.buildVessel(ColumnMode.VIRTUAL, rosetta, bagsVirtual, sendRaw, sendHex, sendField, sendKey));
      return fleet;
   }

   protected ComposerVessel buildVessel(ColumnMode mode, Rosetta rosetta, Map bags, RecordDataValues sendRaw, RecordDataValues sendHex, RecordDataValues sendField, SupplementalDataValues sendKey) {
      ComposerVessel vessel = new ComposerVessel();
      bags.forEach((column, bag) -> {
         if (this.forward(bag)) {
            TableColumn tableColumn = null;
            switch (mode) {
               case REAL:
                  tableColumn = (TableColumn)rosetta.getLogMinerRecord().getTable().getColumnsNames().get(column);
                  break;
               case VIRTUAL:
                  tableColumn = PseudoColumn.obtainPseudoColumnByName(column).getColumn();
            }

            if (sendRaw != RecordDataValues.OMIT) {
               this.includeRaw(mode, rosetta, vessel, tableColumn, column, bag);
            }

            if (sendHex != RecordDataValues.OMIT) {
               this.includeHex(mode, rosetta, vessel, tableColumn, column, bag);
            }

            if (sendField != RecordDataValues.OMIT) {
               this.includeField(mode, rosetta, vessel, tableColumn, column, bag);
            }
         } else {
            vessel.classify(bag);
         }

      });
      if (mode == ColumnMode.REAL && sendKey != SupplementalDataValues.OMIT) {
         rosetta.getLogMinerRecord().getTable().getPrimaryNames().keySet().forEach((column) -> {
            OracleColumnType type = ((TableColumn)rosetta.getLogMinerRecord().getTable().getColumnsNames().get(column)).getVariety();
            DecoderBag bag = (DecoderBag)bags.get(column);
            if (this.forward(bag)) {
               Field field = null;
               if (type.jdbc != null) {
                  field = type.field(bag.end);
               } else if (bag.hex != null) {
                  field = Field.create(bag.hex);
               } else {
                  field = Field.create(bag.raw);
               }

               vessel.putKeyField(column, field, bag);
            } else {
               vessel.classify(bag);
            }

         });
      }

      return vessel;
   }

   private boolean forward(DecoderBag bag) {
      return (bag.meinong == MeinongClass.MISSING || bag.meinong == MeinongClass.VOID) && this.realm.getConfiguration().data.missingColumns == MissingColumnValues.FORWARD || bag.meinong == MeinongClass.EMPTY && this.realm.getConfiguration().data.nullColumns == NullColumnValues.FORWARD || bag.meinong == MeinongClass.PRESENT;
   }

   private void includeRaw(ColumnMode mode, Rosetta rosetta, ComposerVessel vessel, TableColumn tableColumn, String column, DecoderBag bag) {
      if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.KEEP && this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.NULL) {
         if (this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.DROP) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1180, new Object[]{this.realm.getConfiguration().data.unsupportedColumns});
         }
      } else {
         Field field = null;
         if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns == UnsupportedColumnValues.NULL) {
            if (this.realm.getConfiguration().data.nullColumns == NullColumnValues.FORWARD) {
               field = Field.create(null);
            }
         } else {
            field = Field.create(bag.raw);
         }

         if (field != null) {
            if (mode == ColumnMode.REAL) {
               this.composeNumericColumnsDigitsStructure(rosetta, tableColumn, column, field);
            }

            vessel.putRawField(column, field, bag);
         }
      }

   }

   private void includeHex(ColumnMode mode, Rosetta rosetta, ComposerVessel vessel, TableColumn tableColumn, String column, DecoderBag bag) {
      if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.KEEP && this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.NULL) {
         if (this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.DROP) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1180, new Object[]{this.realm.getConfiguration().data.unsupportedColumns});
         }
      } else {
         Field field = null;
         if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns == UnsupportedColumnValues.NULL) {
            if (this.realm.getConfiguration().data.nullColumns == NullColumnValues.FORWARD) {
               field = Field.create(null);
            }
         } else {
            field = Field.create(bag.hex);
         }

         if (field != null) {
            if (mode == ColumnMode.REAL) {
               this.composeNumericColumnsDigitsStructure(rosetta, tableColumn, column, field);
            }

            vessel.putHexField(column, field, bag);
         }
      }

   }

   private void includeField(ColumnMode mode, Rosetta rosetta, ComposerVessel vessel, TableColumn tableColumn, String column, DecoderBag bag) {
      if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.KEEP && this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.NULL) {
         if (this.realm.getConfiguration().data.unsupportedColumns != UnsupportedColumnValues.DROP) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1180, new Object[]{this.realm.getConfiguration().data.unsupportedColumns});
         }
      } else {
         OracleColumnType type = tableColumn.getVariety();
         Field field = null;
         if (type.jdbc == null) {
            if (bag.hex != null) {
               if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns == UnsupportedColumnValues.NULL) {
                  if (this.realm.getConfiguration().data.nullColumns == NullColumnValues.FORWARD) {
                     field = Field.create(null);
                  }
               } else {
                  field = Field.create(bag.hex);
               }
            } else if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns == UnsupportedColumnValues.NULL) {
               if (this.realm.getConfiguration().data.nullColumns == NullColumnValues.FORWARD) {
                  field = Field.create(null);
               }
            } else {
               field = Field.create(bag.raw);
            }
         } else {
            if (bag.support == ColumnSupport.UNSUPPORTED && this.realm.getConfiguration().data.unsupportedColumns == UnsupportedColumnValues.NULL) {
               if (this.realm.getConfiguration().data.nullColumns == NullColumnValues.FORWARD) {
                  field = type.field(bag.end.getClass().cast(null));
               }
            } else {
               field = type.field(bag.end);
            }

            if (field != null && mode == ColumnMode.REAL) {
               this.composeNumericColumnsDigitsStructure(rosetta, tableColumn, column, field);
            }
         }

         if (field != null) {
            this.composeColumnsPresenceAnnotations(rosetta, tableColumn, column, bag, field);
            vessel.putEndField(column, field, bag);
         }
      }

   }
}
