package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import org.antlr.v4.runtime.tree.ParseTreeListener;

public interface PlSqlParserListener extends ParseTreeListener {
   void enterSql_script(PlSqlParser.Sql_scriptContext var1);

   void exitSql_script(PlSqlParser.Sql_scriptContext var1);

   void enterUnit_statement(PlSqlParser.Unit_statementContext var1);

   void exitUnit_statement(PlSqlParser.Unit_statementContext var1);

   void enterDrop_function(PlSqlParser.Drop_functionContext var1);

   void exitDrop_function(PlSqlParser.Drop_functionContext var1);

   void enterAlter_function(PlSqlParser.Alter_functionContext var1);

   void exitAlter_function(PlSqlParser.Alter_functionContext var1);

   void enterCreate_function_body(PlSqlParser.Create_function_bodyContext var1);

   void exitCreate_function_body(PlSqlParser.Create_function_bodyContext var1);

   void enterParallel_enable_clause(PlSqlParser.Parallel_enable_clauseContext var1);

   void exitParallel_enable_clause(PlSqlParser.Parallel_enable_clauseContext var1);

   void enterPartition_by_clause(PlSqlParser.Partition_by_clauseContext var1);

   void exitPartition_by_clause(PlSqlParser.Partition_by_clauseContext var1);

   void enterResult_cache_clause(PlSqlParser.Result_cache_clauseContext var1);

   void exitResult_cache_clause(PlSqlParser.Result_cache_clauseContext var1);

   void enterRelies_on_part(PlSqlParser.Relies_on_partContext var1);

   void exitRelies_on_part(PlSqlParser.Relies_on_partContext var1);

   void enterStreaming_clause(PlSqlParser.Streaming_clauseContext var1);

   void exitStreaming_clause(PlSqlParser.Streaming_clauseContext var1);

   void enterDrop_package(PlSqlParser.Drop_packageContext var1);

   void exitDrop_package(PlSqlParser.Drop_packageContext var1);

   void enterAlter_package(PlSqlParser.Alter_packageContext var1);

   void exitAlter_package(PlSqlParser.Alter_packageContext var1);

   void enterCreate_package(PlSqlParser.Create_packageContext var1);

   void exitCreate_package(PlSqlParser.Create_packageContext var1);

   void enterCreate_package_body(PlSqlParser.Create_package_bodyContext var1);

   void exitCreate_package_body(PlSqlParser.Create_package_bodyContext var1);

   void enterPackage_obj_spec(PlSqlParser.Package_obj_specContext var1);

   void exitPackage_obj_spec(PlSqlParser.Package_obj_specContext var1);

   void enterProcedure_spec(PlSqlParser.Procedure_specContext var1);

   void exitProcedure_spec(PlSqlParser.Procedure_specContext var1);

   void enterFunction_spec(PlSqlParser.Function_specContext var1);

   void exitFunction_spec(PlSqlParser.Function_specContext var1);

   void enterPackage_obj_body(PlSqlParser.Package_obj_bodyContext var1);

   void exitPackage_obj_body(PlSqlParser.Package_obj_bodyContext var1);

   void enterDrop_procedure(PlSqlParser.Drop_procedureContext var1);

   void exitDrop_procedure(PlSqlParser.Drop_procedureContext var1);

   void enterAlter_procedure(PlSqlParser.Alter_procedureContext var1);

   void exitAlter_procedure(PlSqlParser.Alter_procedureContext var1);

   void enterFunction_body(PlSqlParser.Function_bodyContext var1);

   void exitFunction_body(PlSqlParser.Function_bodyContext var1);

   void enterProcedure_body(PlSqlParser.Procedure_bodyContext var1);

   void exitProcedure_body(PlSqlParser.Procedure_bodyContext var1);

   void enterCreate_procedure_body(PlSqlParser.Create_procedure_bodyContext var1);

   void exitCreate_procedure_body(PlSqlParser.Create_procedure_bodyContext var1);

   void enterDrop_trigger(PlSqlParser.Drop_triggerContext var1);

   void exitDrop_trigger(PlSqlParser.Drop_triggerContext var1);

   void enterAlter_trigger(PlSqlParser.Alter_triggerContext var1);

   void exitAlter_trigger(PlSqlParser.Alter_triggerContext var1);

   void enterCreate_trigger(PlSqlParser.Create_triggerContext var1);

   void exitCreate_trigger(PlSqlParser.Create_triggerContext var1);

   void enterTrigger_follows_clause(PlSqlParser.Trigger_follows_clauseContext var1);

   void exitTrigger_follows_clause(PlSqlParser.Trigger_follows_clauseContext var1);

   void enterTrigger_when_clause(PlSqlParser.Trigger_when_clauseContext var1);

   void exitTrigger_when_clause(PlSqlParser.Trigger_when_clauseContext var1);

   void enterSimple_dml_trigger(PlSqlParser.Simple_dml_triggerContext var1);

   void exitSimple_dml_trigger(PlSqlParser.Simple_dml_triggerContext var1);

   void enterFor_each_row(PlSqlParser.For_each_rowContext var1);

   void exitFor_each_row(PlSqlParser.For_each_rowContext var1);

   void enterCompound_dml_trigger(PlSqlParser.Compound_dml_triggerContext var1);

   void exitCompound_dml_trigger(PlSqlParser.Compound_dml_triggerContext var1);

   void enterNon_dml_trigger(PlSqlParser.Non_dml_triggerContext var1);

   void exitNon_dml_trigger(PlSqlParser.Non_dml_triggerContext var1);

   void enterTrigger_body(PlSqlParser.Trigger_bodyContext var1);

   void exitTrigger_body(PlSqlParser.Trigger_bodyContext var1);

   void enterRoutine_clause(PlSqlParser.Routine_clauseContext var1);

   void exitRoutine_clause(PlSqlParser.Routine_clauseContext var1);

   void enterCompound_trigger_block(PlSqlParser.Compound_trigger_blockContext var1);

   void exitCompound_trigger_block(PlSqlParser.Compound_trigger_blockContext var1);

   void enterTiming_point_section(PlSqlParser.Timing_point_sectionContext var1);

   void exitTiming_point_section(PlSqlParser.Timing_point_sectionContext var1);

   void enterNon_dml_event(PlSqlParser.Non_dml_eventContext var1);

   void exitNon_dml_event(PlSqlParser.Non_dml_eventContext var1);

   void enterDml_event_clause(PlSqlParser.Dml_event_clauseContext var1);

   void exitDml_event_clause(PlSqlParser.Dml_event_clauseContext var1);

   void enterDml_event_element(PlSqlParser.Dml_event_elementContext var1);

   void exitDml_event_element(PlSqlParser.Dml_event_elementContext var1);

   void enterDml_event_nested_clause(PlSqlParser.Dml_event_nested_clauseContext var1);

   void exitDml_event_nested_clause(PlSqlParser.Dml_event_nested_clauseContext var1);

   void enterReferencing_clause(PlSqlParser.Referencing_clauseContext var1);

   void exitReferencing_clause(PlSqlParser.Referencing_clauseContext var1);

   void enterReferencing_element(PlSqlParser.Referencing_elementContext var1);

   void exitReferencing_element(PlSqlParser.Referencing_elementContext var1);

   void enterDrop_type(PlSqlParser.Drop_typeContext var1);

   void exitDrop_type(PlSqlParser.Drop_typeContext var1);

   void enterAlter_type(PlSqlParser.Alter_typeContext var1);

   void exitAlter_type(PlSqlParser.Alter_typeContext var1);

   void enterCompile_type_clause(PlSqlParser.Compile_type_clauseContext var1);

   void exitCompile_type_clause(PlSqlParser.Compile_type_clauseContext var1);

   void enterReplace_type_clause(PlSqlParser.Replace_type_clauseContext var1);

   void exitReplace_type_clause(PlSqlParser.Replace_type_clauseContext var1);

   void enterAlter_method_spec(PlSqlParser.Alter_method_specContext var1);

   void exitAlter_method_spec(PlSqlParser.Alter_method_specContext var1);

   void enterAlter_method_element(PlSqlParser.Alter_method_elementContext var1);

   void exitAlter_method_element(PlSqlParser.Alter_method_elementContext var1);

   void enterAlter_attribute_definition(PlSqlParser.Alter_attribute_definitionContext var1);

   void exitAlter_attribute_definition(PlSqlParser.Alter_attribute_definitionContext var1);

   void enterAttribute_definition(PlSqlParser.Attribute_definitionContext var1);

   void exitAttribute_definition(PlSqlParser.Attribute_definitionContext var1);

   void enterAlter_collection_clauses(PlSqlParser.Alter_collection_clausesContext var1);

   void exitAlter_collection_clauses(PlSqlParser.Alter_collection_clausesContext var1);

   void enterDependent_handling_clause(PlSqlParser.Dependent_handling_clauseContext var1);

   void exitDependent_handling_clause(PlSqlParser.Dependent_handling_clauseContext var1);

   void enterDependent_exceptions_part(PlSqlParser.Dependent_exceptions_partContext var1);

   void exitDependent_exceptions_part(PlSqlParser.Dependent_exceptions_partContext var1);

   void enterCreate_type(PlSqlParser.Create_typeContext var1);

   void exitCreate_type(PlSqlParser.Create_typeContext var1);

   void enterType_definition(PlSqlParser.Type_definitionContext var1);

   void exitType_definition(PlSqlParser.Type_definitionContext var1);

   void enterObject_type_def(PlSqlParser.Object_type_defContext var1);

   void exitObject_type_def(PlSqlParser.Object_type_defContext var1);

   void enterObject_as_part(PlSqlParser.Object_as_partContext var1);

   void exitObject_as_part(PlSqlParser.Object_as_partContext var1);

   void enterObject_under_part(PlSqlParser.Object_under_partContext var1);

   void exitObject_under_part(PlSqlParser.Object_under_partContext var1);

   void enterNested_table_type_def(PlSqlParser.Nested_table_type_defContext var1);

   void exitNested_table_type_def(PlSqlParser.Nested_table_type_defContext var1);

   void enterSqlj_object_type(PlSqlParser.Sqlj_object_typeContext var1);

   void exitSqlj_object_type(PlSqlParser.Sqlj_object_typeContext var1);

   void enterType_body(PlSqlParser.Type_bodyContext var1);

   void exitType_body(PlSqlParser.Type_bodyContext var1);

   void enterType_body_elements(PlSqlParser.Type_body_elementsContext var1);

   void exitType_body_elements(PlSqlParser.Type_body_elementsContext var1);

   void enterMap_order_func_declaration(PlSqlParser.Map_order_func_declarationContext var1);

   void exitMap_order_func_declaration(PlSqlParser.Map_order_func_declarationContext var1);

   void enterSubprog_decl_in_type(PlSqlParser.Subprog_decl_in_typeContext var1);

   void exitSubprog_decl_in_type(PlSqlParser.Subprog_decl_in_typeContext var1);

   void enterProc_decl_in_type(PlSqlParser.Proc_decl_in_typeContext var1);

   void exitProc_decl_in_type(PlSqlParser.Proc_decl_in_typeContext var1);

   void enterFunc_decl_in_type(PlSqlParser.Func_decl_in_typeContext var1);

   void exitFunc_decl_in_type(PlSqlParser.Func_decl_in_typeContext var1);

   void enterConstructor_declaration(PlSqlParser.Constructor_declarationContext var1);

   void exitConstructor_declaration(PlSqlParser.Constructor_declarationContext var1);

   void enterModifier_clause(PlSqlParser.Modifier_clauseContext var1);

   void exitModifier_clause(PlSqlParser.Modifier_clauseContext var1);

   void enterObject_member_spec(PlSqlParser.Object_member_specContext var1);

   void exitObject_member_spec(PlSqlParser.Object_member_specContext var1);

   void enterSqlj_object_type_attr(PlSqlParser.Sqlj_object_type_attrContext var1);

   void exitSqlj_object_type_attr(PlSqlParser.Sqlj_object_type_attrContext var1);

   void enterElement_spec(PlSqlParser.Element_specContext var1);

   void exitElement_spec(PlSqlParser.Element_specContext var1);

   void enterElement_spec_options(PlSqlParser.Element_spec_optionsContext var1);

   void exitElement_spec_options(PlSqlParser.Element_spec_optionsContext var1);

   void enterSubprogram_spec(PlSqlParser.Subprogram_specContext var1);

   void exitSubprogram_spec(PlSqlParser.Subprogram_specContext var1);

   void enterOverriding_subprogram_spec(PlSqlParser.Overriding_subprogram_specContext var1);

   void exitOverriding_subprogram_spec(PlSqlParser.Overriding_subprogram_specContext var1);

   void enterOverriding_function_spec(PlSqlParser.Overriding_function_specContext var1);

   void exitOverriding_function_spec(PlSqlParser.Overriding_function_specContext var1);

   void enterType_procedure_spec(PlSqlParser.Type_procedure_specContext var1);

   void exitType_procedure_spec(PlSqlParser.Type_procedure_specContext var1);

   void enterType_function_spec(PlSqlParser.Type_function_specContext var1);

   void exitType_function_spec(PlSqlParser.Type_function_specContext var1);

   void enterConstructor_spec(PlSqlParser.Constructor_specContext var1);

   void exitConstructor_spec(PlSqlParser.Constructor_specContext var1);

   void enterMap_order_function_spec(PlSqlParser.Map_order_function_specContext var1);

   void exitMap_order_function_spec(PlSqlParser.Map_order_function_specContext var1);

   void enterPragma_clause(PlSqlParser.Pragma_clauseContext var1);

   void exitPragma_clause(PlSqlParser.Pragma_clauseContext var1);

   void enterPragma_elements(PlSqlParser.Pragma_elementsContext var1);

   void exitPragma_elements(PlSqlParser.Pragma_elementsContext var1);

   void enterType_elements_parameter(PlSqlParser.Type_elements_parameterContext var1);

   void exitType_elements_parameter(PlSqlParser.Type_elements_parameterContext var1);

   void enterDrop_sequence(PlSqlParser.Drop_sequenceContext var1);

   void exitDrop_sequence(PlSqlParser.Drop_sequenceContext var1);

   void enterAlter_sequence(PlSqlParser.Alter_sequenceContext var1);

   void exitAlter_sequence(PlSqlParser.Alter_sequenceContext var1);

   void enterAlter_session(PlSqlParser.Alter_sessionContext var1);

   void exitAlter_session(PlSqlParser.Alter_sessionContext var1);

   void enterAlter_session_set_clause(PlSqlParser.Alter_session_set_clauseContext var1);

   void exitAlter_session_set_clause(PlSqlParser.Alter_session_set_clauseContext var1);

   void enterCreate_sequence(PlSqlParser.Create_sequenceContext var1);

   void exitCreate_sequence(PlSqlParser.Create_sequenceContext var1);

   void enterSequence_spec(PlSqlParser.Sequence_specContext var1);

   void exitSequence_spec(PlSqlParser.Sequence_specContext var1);

   void enterSequence_start_clause(PlSqlParser.Sequence_start_clauseContext var1);

   void exitSequence_start_clause(PlSqlParser.Sequence_start_clauseContext var1);

   void enterCreate_index(PlSqlParser.Create_indexContext var1);

   void exitCreate_index(PlSqlParser.Create_indexContext var1);

   void enterCluster_index_clause(PlSqlParser.Cluster_index_clauseContext var1);

   void exitCluster_index_clause(PlSqlParser.Cluster_index_clauseContext var1);

   void enterCluster_name(PlSqlParser.Cluster_nameContext var1);

   void exitCluster_name(PlSqlParser.Cluster_nameContext var1);

   void enterTable_index_clause(PlSqlParser.Table_index_clauseContext var1);

   void exitTable_index_clause(PlSqlParser.Table_index_clauseContext var1);

   void enterBitmap_join_index_clause(PlSqlParser.Bitmap_join_index_clauseContext var1);

   void exitBitmap_join_index_clause(PlSqlParser.Bitmap_join_index_clauseContext var1);

   void enterIndex_expr(PlSqlParser.Index_exprContext var1);

   void exitIndex_expr(PlSqlParser.Index_exprContext var1);

   void enterIndex_properties(PlSqlParser.Index_propertiesContext var1);

   void exitIndex_properties(PlSqlParser.Index_propertiesContext var1);

   void enterDomain_index_clause(PlSqlParser.Domain_index_clauseContext var1);

   void exitDomain_index_clause(PlSqlParser.Domain_index_clauseContext var1);

   void enterLocal_domain_index_clause(PlSqlParser.Local_domain_index_clauseContext var1);

   void exitLocal_domain_index_clause(PlSqlParser.Local_domain_index_clauseContext var1);

   void enterXmlindex_clause(PlSqlParser.Xmlindex_clauseContext var1);

   void exitXmlindex_clause(PlSqlParser.Xmlindex_clauseContext var1);

   void enterLocal_xmlindex_clause(PlSqlParser.Local_xmlindex_clauseContext var1);

   void exitLocal_xmlindex_clause(PlSqlParser.Local_xmlindex_clauseContext var1);

   void enterGlobal_partitioned_index(PlSqlParser.Global_partitioned_indexContext var1);

   void exitGlobal_partitioned_index(PlSqlParser.Global_partitioned_indexContext var1);

   void enterIndex_partitioning_clause(PlSqlParser.Index_partitioning_clauseContext var1);

   void exitIndex_partitioning_clause(PlSqlParser.Index_partitioning_clauseContext var1);

   void enterLocal_partitioned_index(PlSqlParser.Local_partitioned_indexContext var1);

   void exitLocal_partitioned_index(PlSqlParser.Local_partitioned_indexContext var1);

   void enterOn_range_partitioned_table(PlSqlParser.On_range_partitioned_tableContext var1);

   void exitOn_range_partitioned_table(PlSqlParser.On_range_partitioned_tableContext var1);

   void enterOn_list_partitioned_table(PlSqlParser.On_list_partitioned_tableContext var1);

   void exitOn_list_partitioned_table(PlSqlParser.On_list_partitioned_tableContext var1);

   void enterPartitioned_table(PlSqlParser.Partitioned_tableContext var1);

   void exitPartitioned_table(PlSqlParser.Partitioned_tableContext var1);

   void enterOn_hash_partitioned_table(PlSqlParser.On_hash_partitioned_tableContext var1);

   void exitOn_hash_partitioned_table(PlSqlParser.On_hash_partitioned_tableContext var1);

   void enterOn_hash_partitioned_clause(PlSqlParser.On_hash_partitioned_clauseContext var1);

   void exitOn_hash_partitioned_clause(PlSqlParser.On_hash_partitioned_clauseContext var1);

   void enterOn_comp_partitioned_table(PlSqlParser.On_comp_partitioned_tableContext var1);

   void exitOn_comp_partitioned_table(PlSqlParser.On_comp_partitioned_tableContext var1);

   void enterOn_comp_partitioned_clause(PlSqlParser.On_comp_partitioned_clauseContext var1);

   void exitOn_comp_partitioned_clause(PlSqlParser.On_comp_partitioned_clauseContext var1);

   void enterIndex_subpartition_clause(PlSqlParser.Index_subpartition_clauseContext var1);

   void exitIndex_subpartition_clause(PlSqlParser.Index_subpartition_clauseContext var1);

   void enterIndex_subpartition_subclause(PlSqlParser.Index_subpartition_subclauseContext var1);

   void exitIndex_subpartition_subclause(PlSqlParser.Index_subpartition_subclauseContext var1);

   void enterOdci_parameters(PlSqlParser.Odci_parametersContext var1);

   void exitOdci_parameters(PlSqlParser.Odci_parametersContext var1);

   void enterIndextype(PlSqlParser.IndextypeContext var1);

   void exitIndextype(PlSqlParser.IndextypeContext var1);

   void enterAlter_index(PlSqlParser.Alter_indexContext var1);

   void exitAlter_index(PlSqlParser.Alter_indexContext var1);

   void enterAlter_index_ops_set1(PlSqlParser.Alter_index_ops_set1Context var1);

   void exitAlter_index_ops_set1(PlSqlParser.Alter_index_ops_set1Context var1);

   void enterAlter_index_ops_set2(PlSqlParser.Alter_index_ops_set2Context var1);

   void exitAlter_index_ops_set2(PlSqlParser.Alter_index_ops_set2Context var1);

   void enterVisible_or_invisible(PlSqlParser.Visible_or_invisibleContext var1);

   void exitVisible_or_invisible(PlSqlParser.Visible_or_invisibleContext var1);

   void enterMonitoring_nomonitoring(PlSqlParser.Monitoring_nomonitoringContext var1);

   void exitMonitoring_nomonitoring(PlSqlParser.Monitoring_nomonitoringContext var1);

   void enterRebuild_clause(PlSqlParser.Rebuild_clauseContext var1);

   void exitRebuild_clause(PlSqlParser.Rebuild_clauseContext var1);

   void enterAlter_index_partitioning(PlSqlParser.Alter_index_partitioningContext var1);

   void exitAlter_index_partitioning(PlSqlParser.Alter_index_partitioningContext var1);

   void enterModify_index_default_attrs(PlSqlParser.Modify_index_default_attrsContext var1);

   void exitModify_index_default_attrs(PlSqlParser.Modify_index_default_attrsContext var1);

   void enterAdd_hash_index_partition(PlSqlParser.Add_hash_index_partitionContext var1);

   void exitAdd_hash_index_partition(PlSqlParser.Add_hash_index_partitionContext var1);

   void enterCoalesce_index_partition(PlSqlParser.Coalesce_index_partitionContext var1);

   void exitCoalesce_index_partition(PlSqlParser.Coalesce_index_partitionContext var1);

   void enterModify_index_partition(PlSqlParser.Modify_index_partitionContext var1);

   void exitModify_index_partition(PlSqlParser.Modify_index_partitionContext var1);

   void enterModify_index_partitions_ops(PlSqlParser.Modify_index_partitions_opsContext var1);

   void exitModify_index_partitions_ops(PlSqlParser.Modify_index_partitions_opsContext var1);

   void enterRename_index_partition(PlSqlParser.Rename_index_partitionContext var1);

   void exitRename_index_partition(PlSqlParser.Rename_index_partitionContext var1);

   void enterDrop_index_partition(PlSqlParser.Drop_index_partitionContext var1);

   void exitDrop_index_partition(PlSqlParser.Drop_index_partitionContext var1);

   void enterSplit_index_partition(PlSqlParser.Split_index_partitionContext var1);

   void exitSplit_index_partition(PlSqlParser.Split_index_partitionContext var1);

   void enterIndex_partition_description(PlSqlParser.Index_partition_descriptionContext var1);

   void exitIndex_partition_description(PlSqlParser.Index_partition_descriptionContext var1);

   void enterModify_index_subpartition(PlSqlParser.Modify_index_subpartitionContext var1);

   void exitModify_index_subpartition(PlSqlParser.Modify_index_subpartitionContext var1);

   void enterPartition_name_old(PlSqlParser.Partition_name_oldContext var1);

   void exitPartition_name_old(PlSqlParser.Partition_name_oldContext var1);

   void enterNew_partition_name(PlSqlParser.New_partition_nameContext var1);

   void exitNew_partition_name(PlSqlParser.New_partition_nameContext var1);

   void enterNew_index_name(PlSqlParser.New_index_nameContext var1);

   void exitNew_index_name(PlSqlParser.New_index_nameContext var1);

   void enterCreate_user(PlSqlParser.Create_userContext var1);

   void exitCreate_user(PlSqlParser.Create_userContext var1);

   void enterAlter_user(PlSqlParser.Alter_userContext var1);

   void exitAlter_user(PlSqlParser.Alter_userContext var1);

   void enterAlter_identified_by(PlSqlParser.Alter_identified_byContext var1);

   void exitAlter_identified_by(PlSqlParser.Alter_identified_byContext var1);

   void enterIdentified_by(PlSqlParser.Identified_byContext var1);

   void exitIdentified_by(PlSqlParser.Identified_byContext var1);

   void enterIdentified_other_clause(PlSqlParser.Identified_other_clauseContext var1);

   void exitIdentified_other_clause(PlSqlParser.Identified_other_clauseContext var1);

   void enterUser_tablespace_clause(PlSqlParser.User_tablespace_clauseContext var1);

   void exitUser_tablespace_clause(PlSqlParser.User_tablespace_clauseContext var1);

   void enterQuota_clause(PlSqlParser.Quota_clauseContext var1);

   void exitQuota_clause(PlSqlParser.Quota_clauseContext var1);

   void enterProfile_clause(PlSqlParser.Profile_clauseContext var1);

   void exitProfile_clause(PlSqlParser.Profile_clauseContext var1);

   void enterRole_clause(PlSqlParser.Role_clauseContext var1);

   void exitRole_clause(PlSqlParser.Role_clauseContext var1);

   void enterUser_default_role_clause(PlSqlParser.User_default_role_clauseContext var1);

   void exitUser_default_role_clause(PlSqlParser.User_default_role_clauseContext var1);

   void enterPassword_expire_clause(PlSqlParser.Password_expire_clauseContext var1);

   void exitPassword_expire_clause(PlSqlParser.Password_expire_clauseContext var1);

   void enterUser_lock_clause(PlSqlParser.User_lock_clauseContext var1);

   void exitUser_lock_clause(PlSqlParser.User_lock_clauseContext var1);

   void enterUser_editions_clause(PlSqlParser.User_editions_clauseContext var1);

   void exitUser_editions_clause(PlSqlParser.User_editions_clauseContext var1);

   void enterAlter_user_editions_clause(PlSqlParser.Alter_user_editions_clauseContext var1);

   void exitAlter_user_editions_clause(PlSqlParser.Alter_user_editions_clauseContext var1);

   void enterProxy_clause(PlSqlParser.Proxy_clauseContext var1);

   void exitProxy_clause(PlSqlParser.Proxy_clauseContext var1);

   void enterContainer_names(PlSqlParser.Container_namesContext var1);

   void exitContainer_names(PlSqlParser.Container_namesContext var1);

   void enterSet_container_data(PlSqlParser.Set_container_dataContext var1);

   void exitSet_container_data(PlSqlParser.Set_container_dataContext var1);

   void enterAdd_rem_container_data(PlSqlParser.Add_rem_container_dataContext var1);

   void exitAdd_rem_container_data(PlSqlParser.Add_rem_container_dataContext var1);

   void enterContainer_data_clause(PlSqlParser.Container_data_clauseContext var1);

   void exitContainer_data_clause(PlSqlParser.Container_data_clauseContext var1);

   void enterAnalyze(PlSqlParser.AnalyzeContext var1);

   void exitAnalyze(PlSqlParser.AnalyzeContext var1);

   void enterPartition_extention_clause(PlSqlParser.Partition_extention_clauseContext var1);

   void exitPartition_extention_clause(PlSqlParser.Partition_extention_clauseContext var1);

   void enterValidation_clauses(PlSqlParser.Validation_clausesContext var1);

   void exitValidation_clauses(PlSqlParser.Validation_clausesContext var1);

   void enterCompute_clauses(PlSqlParser.Compute_clausesContext var1);

   void exitCompute_clauses(PlSqlParser.Compute_clausesContext var1);

   void enterFor_clause(PlSqlParser.For_clauseContext var1);

   void exitFor_clause(PlSqlParser.For_clauseContext var1);

   void enterOnline_or_offline(PlSqlParser.Online_or_offlineContext var1);

   void exitOnline_or_offline(PlSqlParser.Online_or_offlineContext var1);

   void enterInto_clause1(PlSqlParser.Into_clause1Context var1);

   void exitInto_clause1(PlSqlParser.Into_clause1Context var1);

   void enterPartition_key_value(PlSqlParser.Partition_key_valueContext var1);

   void exitPartition_key_value(PlSqlParser.Partition_key_valueContext var1);

   void enterSubpartition_key_value(PlSqlParser.Subpartition_key_valueContext var1);

   void exitSubpartition_key_value(PlSqlParser.Subpartition_key_valueContext var1);

   void enterAssociate_statistics(PlSqlParser.Associate_statisticsContext var1);

   void exitAssociate_statistics(PlSqlParser.Associate_statisticsContext var1);

   void enterColumn_association(PlSqlParser.Column_associationContext var1);

   void exitColumn_association(PlSqlParser.Column_associationContext var1);

   void enterFunction_association(PlSqlParser.Function_associationContext var1);

   void exitFunction_association(PlSqlParser.Function_associationContext var1);

   void enterIndextype_name(PlSqlParser.Indextype_nameContext var1);

   void exitIndextype_name(PlSqlParser.Indextype_nameContext var1);

   void enterUsing_statistics_type(PlSqlParser.Using_statistics_typeContext var1);

   void exitUsing_statistics_type(PlSqlParser.Using_statistics_typeContext var1);

   void enterStatistics_type_name(PlSqlParser.Statistics_type_nameContext var1);

   void exitStatistics_type_name(PlSqlParser.Statistics_type_nameContext var1);

   void enterDefault_cost_clause(PlSqlParser.Default_cost_clauseContext var1);

   void exitDefault_cost_clause(PlSqlParser.Default_cost_clauseContext var1);

   void enterCpu_cost(PlSqlParser.Cpu_costContext var1);

   void exitCpu_cost(PlSqlParser.Cpu_costContext var1);

   void enterIo_cost(PlSqlParser.Io_costContext var1);

   void exitIo_cost(PlSqlParser.Io_costContext var1);

   void enterNetwork_cost(PlSqlParser.Network_costContext var1);

   void exitNetwork_cost(PlSqlParser.Network_costContext var1);

   void enterDefault_selectivity_clause(PlSqlParser.Default_selectivity_clauseContext var1);

   void exitDefault_selectivity_clause(PlSqlParser.Default_selectivity_clauseContext var1);

   void enterDefault_selectivity(PlSqlParser.Default_selectivityContext var1);

   void exitDefault_selectivity(PlSqlParser.Default_selectivityContext var1);

   void enterStorage_table_clause(PlSqlParser.Storage_table_clauseContext var1);

   void exitStorage_table_clause(PlSqlParser.Storage_table_clauseContext var1);

   void enterUnified_auditing(PlSqlParser.Unified_auditingContext var1);

   void exitUnified_auditing(PlSqlParser.Unified_auditingContext var1);

   void enterPolicy_name(PlSqlParser.Policy_nameContext var1);

   void exitPolicy_name(PlSqlParser.Policy_nameContext var1);

   void enterAudit_traditional(PlSqlParser.Audit_traditionalContext var1);

   void exitAudit_traditional(PlSqlParser.Audit_traditionalContext var1);

   void enterAudit_direct_path(PlSqlParser.Audit_direct_pathContext var1);

   void exitAudit_direct_path(PlSqlParser.Audit_direct_pathContext var1);

   void enterAudit_container_clause(PlSqlParser.Audit_container_clauseContext var1);

   void exitAudit_container_clause(PlSqlParser.Audit_container_clauseContext var1);

   void enterAudit_operation_clause(PlSqlParser.Audit_operation_clauseContext var1);

   void exitAudit_operation_clause(PlSqlParser.Audit_operation_clauseContext var1);

   void enterAuditing_by_clause(PlSqlParser.Auditing_by_clauseContext var1);

   void exitAuditing_by_clause(PlSqlParser.Auditing_by_clauseContext var1);

   void enterAudit_user(PlSqlParser.Audit_userContext var1);

   void exitAudit_user(PlSqlParser.Audit_userContext var1);

   void enterAudit_schema_object_clause(PlSqlParser.Audit_schema_object_clauseContext var1);

   void exitAudit_schema_object_clause(PlSqlParser.Audit_schema_object_clauseContext var1);

   void enterSql_operation(PlSqlParser.Sql_operationContext var1);

   void exitSql_operation(PlSqlParser.Sql_operationContext var1);

   void enterAuditing_on_clause(PlSqlParser.Auditing_on_clauseContext var1);

   void exitAuditing_on_clause(PlSqlParser.Auditing_on_clauseContext var1);

   void enterModel_name(PlSqlParser.Model_nameContext var1);

   void exitModel_name(PlSqlParser.Model_nameContext var1);

   void enterObject_name(PlSqlParser.Object_nameContext var1);

   void exitObject_name(PlSqlParser.Object_nameContext var1);

   void enterProfile_name(PlSqlParser.Profile_nameContext var1);

   void exitProfile_name(PlSqlParser.Profile_nameContext var1);

   void enterSql_statement_shortcut(PlSqlParser.Sql_statement_shortcutContext var1);

   void exitSql_statement_shortcut(PlSqlParser.Sql_statement_shortcutContext var1);

   void enterDrop_index(PlSqlParser.Drop_indexContext var1);

   void exitDrop_index(PlSqlParser.Drop_indexContext var1);

   void enterRename_object(PlSqlParser.Rename_objectContext var1);

   void exitRename_object(PlSqlParser.Rename_objectContext var1);

   void enterGrant_statement(PlSqlParser.Grant_statementContext var1);

   void exitGrant_statement(PlSqlParser.Grant_statementContext var1);

   void enterContainer_clause(PlSqlParser.Container_clauseContext var1);

   void exitContainer_clause(PlSqlParser.Container_clauseContext var1);

   void enterCreate_directory(PlSqlParser.Create_directoryContext var1);

   void exitCreate_directory(PlSqlParser.Create_directoryContext var1);

   void enterDirectory_name(PlSqlParser.Directory_nameContext var1);

   void exitDirectory_name(PlSqlParser.Directory_nameContext var1);

   void enterDirectory_path(PlSqlParser.Directory_pathContext var1);

   void exitDirectory_path(PlSqlParser.Directory_pathContext var1);

   void enterAlter_library(PlSqlParser.Alter_libraryContext var1);

   void exitAlter_library(PlSqlParser.Alter_libraryContext var1);

   void enterLibrary_editionable(PlSqlParser.Library_editionableContext var1);

   void exitLibrary_editionable(PlSqlParser.Library_editionableContext var1);

   void enterLibrary_debug(PlSqlParser.Library_debugContext var1);

   void exitLibrary_debug(PlSqlParser.Library_debugContext var1);

   void enterCompiler_parameters_clause(PlSqlParser.Compiler_parameters_clauseContext var1);

   void exitCompiler_parameters_clause(PlSqlParser.Compiler_parameters_clauseContext var1);

   void enterParameter_value(PlSqlParser.Parameter_valueContext var1);

   void exitParameter_value(PlSqlParser.Parameter_valueContext var1);

   void enterLibrary_name(PlSqlParser.Library_nameContext var1);

   void exitLibrary_name(PlSqlParser.Library_nameContext var1);

   void enterAlter_view(PlSqlParser.Alter_viewContext var1);

   void exitAlter_view(PlSqlParser.Alter_viewContext var1);

   void enterAlter_view_editionable(PlSqlParser.Alter_view_editionableContext var1);

   void exitAlter_view_editionable(PlSqlParser.Alter_view_editionableContext var1);

   void enterCreate_view(PlSqlParser.Create_viewContext var1);

   void exitCreate_view(PlSqlParser.Create_viewContext var1);

   void enterView_options(PlSqlParser.View_optionsContext var1);

   void exitView_options(PlSqlParser.View_optionsContext var1);

   void enterView_alias_constraint(PlSqlParser.View_alias_constraintContext var1);

   void exitView_alias_constraint(PlSqlParser.View_alias_constraintContext var1);

   void enterObject_view_clause(PlSqlParser.Object_view_clauseContext var1);

   void exitObject_view_clause(PlSqlParser.Object_view_clauseContext var1);

   void enterInline_constraint(PlSqlParser.Inline_constraintContext var1);

   void exitInline_constraint(PlSqlParser.Inline_constraintContext var1);

   void enterInline_ref_constraint(PlSqlParser.Inline_ref_constraintContext var1);

   void exitInline_ref_constraint(PlSqlParser.Inline_ref_constraintContext var1);

   void enterOut_of_line_ref_constraint(PlSqlParser.Out_of_line_ref_constraintContext var1);

   void exitOut_of_line_ref_constraint(PlSqlParser.Out_of_line_ref_constraintContext var1);

   void enterOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext var1);

   void exitOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext var1);

   void enterConstraint_state(PlSqlParser.Constraint_stateContext var1);

   void exitConstraint_state(PlSqlParser.Constraint_stateContext var1);

   void enterAlter_tablespace(PlSqlParser.Alter_tablespaceContext var1);

   void exitAlter_tablespace(PlSqlParser.Alter_tablespaceContext var1);

   void enterDatafile_tempfile_clauses(PlSqlParser.Datafile_tempfile_clausesContext var1);

   void exitDatafile_tempfile_clauses(PlSqlParser.Datafile_tempfile_clausesContext var1);

   void enterTablespace_logging_clauses(PlSqlParser.Tablespace_logging_clausesContext var1);

   void exitTablespace_logging_clauses(PlSqlParser.Tablespace_logging_clausesContext var1);

   void enterTablespace_group_clause(PlSqlParser.Tablespace_group_clauseContext var1);

   void exitTablespace_group_clause(PlSqlParser.Tablespace_group_clauseContext var1);

   void enterTablespace_group_name(PlSqlParser.Tablespace_group_nameContext var1);

   void exitTablespace_group_name(PlSqlParser.Tablespace_group_nameContext var1);

   void enterTablespace_state_clauses(PlSqlParser.Tablespace_state_clausesContext var1);

   void exitTablespace_state_clauses(PlSqlParser.Tablespace_state_clausesContext var1);

   void enterFlashback_mode_clause(PlSqlParser.Flashback_mode_clauseContext var1);

   void exitFlashback_mode_clause(PlSqlParser.Flashback_mode_clauseContext var1);

   void enterNew_tablespace_name(PlSqlParser.New_tablespace_nameContext var1);

   void exitNew_tablespace_name(PlSqlParser.New_tablespace_nameContext var1);

   void enterCreate_tablespace(PlSqlParser.Create_tablespaceContext var1);

   void exitCreate_tablespace(PlSqlParser.Create_tablespaceContext var1);

   void enterPermanent_tablespace_clause(PlSqlParser.Permanent_tablespace_clauseContext var1);

   void exitPermanent_tablespace_clause(PlSqlParser.Permanent_tablespace_clauseContext var1);

   void enterTablespace_encryption_spec(PlSqlParser.Tablespace_encryption_specContext var1);

   void exitTablespace_encryption_spec(PlSqlParser.Tablespace_encryption_specContext var1);

   void enterLogging_clause(PlSqlParser.Logging_clauseContext var1);

   void exitLogging_clause(PlSqlParser.Logging_clauseContext var1);

   void enterExtent_management_clause(PlSqlParser.Extent_management_clauseContext var1);

   void exitExtent_management_clause(PlSqlParser.Extent_management_clauseContext var1);

   void enterSegment_management_clause(PlSqlParser.Segment_management_clauseContext var1);

   void exitSegment_management_clause(PlSqlParser.Segment_management_clauseContext var1);

   void enterTemporary_tablespace_clause(PlSqlParser.Temporary_tablespace_clauseContext var1);

   void exitTemporary_tablespace_clause(PlSqlParser.Temporary_tablespace_clauseContext var1);

   void enterUndo_tablespace_clause(PlSqlParser.Undo_tablespace_clauseContext var1);

   void exitUndo_tablespace_clause(PlSqlParser.Undo_tablespace_clauseContext var1);

   void enterTablespace_retention_clause(PlSqlParser.Tablespace_retention_clauseContext var1);

   void exitTablespace_retention_clause(PlSqlParser.Tablespace_retention_clauseContext var1);

   void enterDatafile_specification(PlSqlParser.Datafile_specificationContext var1);

   void exitDatafile_specification(PlSqlParser.Datafile_specificationContext var1);

   void enterTempfile_specification(PlSqlParser.Tempfile_specificationContext var1);

   void exitTempfile_specification(PlSqlParser.Tempfile_specificationContext var1);

   void enterDatafile_tempfile_spec(PlSqlParser.Datafile_tempfile_specContext var1);

   void exitDatafile_tempfile_spec(PlSqlParser.Datafile_tempfile_specContext var1);

   void enterRedo_log_file_spec(PlSqlParser.Redo_log_file_specContext var1);

   void exitRedo_log_file_spec(PlSqlParser.Redo_log_file_specContext var1);

   void enterAutoextend_clause(PlSqlParser.Autoextend_clauseContext var1);

   void exitAutoextend_clause(PlSqlParser.Autoextend_clauseContext var1);

   void enterMaxsize_clause(PlSqlParser.Maxsize_clauseContext var1);

   void exitMaxsize_clause(PlSqlParser.Maxsize_clauseContext var1);

   void enterBuild_clause(PlSqlParser.Build_clauseContext var1);

   void exitBuild_clause(PlSqlParser.Build_clauseContext var1);

   void enterParallel_clause(PlSqlParser.Parallel_clauseContext var1);

   void exitParallel_clause(PlSqlParser.Parallel_clauseContext var1);

   void enterAlter_materialized_view(PlSqlParser.Alter_materialized_viewContext var1);

   void exitAlter_materialized_view(PlSqlParser.Alter_materialized_viewContext var1);

   void enterAlter_mv_option1(PlSqlParser.Alter_mv_option1Context var1);

   void exitAlter_mv_option1(PlSqlParser.Alter_mv_option1Context var1);

   void enterAlter_mv_refresh(PlSqlParser.Alter_mv_refreshContext var1);

   void exitAlter_mv_refresh(PlSqlParser.Alter_mv_refreshContext var1);

   void enterRollback_segment(PlSqlParser.Rollback_segmentContext var1);

   void exitRollback_segment(PlSqlParser.Rollback_segmentContext var1);

   void enterModify_mv_column_clause(PlSqlParser.Modify_mv_column_clauseContext var1);

   void exitModify_mv_column_clause(PlSqlParser.Modify_mv_column_clauseContext var1);

   void enterAlter_materialized_view_log(PlSqlParser.Alter_materialized_view_logContext var1);

   void exitAlter_materialized_view_log(PlSqlParser.Alter_materialized_view_logContext var1);

   void enterAdd_mv_log_column_clause(PlSqlParser.Add_mv_log_column_clauseContext var1);

   void exitAdd_mv_log_column_clause(PlSqlParser.Add_mv_log_column_clauseContext var1);

   void enterMove_mv_log_clause(PlSqlParser.Move_mv_log_clauseContext var1);

   void exitMove_mv_log_clause(PlSqlParser.Move_mv_log_clauseContext var1);

   void enterMv_log_augmentation(PlSqlParser.Mv_log_augmentationContext var1);

   void exitMv_log_augmentation(PlSqlParser.Mv_log_augmentationContext var1);

   void enterDatetime_expr(PlSqlParser.Datetime_exprContext var1);

   void exitDatetime_expr(PlSqlParser.Datetime_exprContext var1);

   void enterInterval_expr(PlSqlParser.Interval_exprContext var1);

   void exitInterval_expr(PlSqlParser.Interval_exprContext var1);

   void enterSynchronous_or_asynchronous(PlSqlParser.Synchronous_or_asynchronousContext var1);

   void exitSynchronous_or_asynchronous(PlSqlParser.Synchronous_or_asynchronousContext var1);

   void enterIncluding_or_excluding(PlSqlParser.Including_or_excludingContext var1);

   void exitIncluding_or_excluding(PlSqlParser.Including_or_excludingContext var1);

   void enterCreate_materialized_view_log(PlSqlParser.Create_materialized_view_logContext var1);

   void exitCreate_materialized_view_log(PlSqlParser.Create_materialized_view_logContext var1);

   void enterNew_values_clause(PlSqlParser.New_values_clauseContext var1);

   void exitNew_values_clause(PlSqlParser.New_values_clauseContext var1);

   void enterMv_log_purge_clause(PlSqlParser.Mv_log_purge_clauseContext var1);

   void exitMv_log_purge_clause(PlSqlParser.Mv_log_purge_clauseContext var1);

   void enterCreate_materialized_view(PlSqlParser.Create_materialized_viewContext var1);

   void exitCreate_materialized_view(PlSqlParser.Create_materialized_viewContext var1);

   void enterCreate_mv_refresh(PlSqlParser.Create_mv_refreshContext var1);

   void exitCreate_mv_refresh(PlSqlParser.Create_mv_refreshContext var1);

   void enterCreate_context(PlSqlParser.Create_contextContext var1);

   void exitCreate_context(PlSqlParser.Create_contextContext var1);

   void enterOracle_namespace(PlSqlParser.Oracle_namespaceContext var1);

   void exitOracle_namespace(PlSqlParser.Oracle_namespaceContext var1);

   void enterCreate_cluster(PlSqlParser.Create_clusterContext var1);

   void exitCreate_cluster(PlSqlParser.Create_clusterContext var1);

   void enterCreate_table(PlSqlParser.Create_tableContext var1);

   void exitCreate_table(PlSqlParser.Create_tableContext var1);

   void enterXmltype_table(PlSqlParser.Xmltype_tableContext var1);

   void exitXmltype_table(PlSqlParser.Xmltype_tableContext var1);

   void enterXmltype_virtual_columns(PlSqlParser.Xmltype_virtual_columnsContext var1);

   void exitXmltype_virtual_columns(PlSqlParser.Xmltype_virtual_columnsContext var1);

   void enterXmltype_column_properties(PlSqlParser.Xmltype_column_propertiesContext var1);

   void exitXmltype_column_properties(PlSqlParser.Xmltype_column_propertiesContext var1);

   void enterXmltype_storage(PlSqlParser.Xmltype_storageContext var1);

   void exitXmltype_storage(PlSqlParser.Xmltype_storageContext var1);

   void enterXmlschema_spec(PlSqlParser.Xmlschema_specContext var1);

   void exitXmlschema_spec(PlSqlParser.Xmlschema_specContext var1);

   void enterObject_table(PlSqlParser.Object_tableContext var1);

   void exitObject_table(PlSqlParser.Object_tableContext var1);

   void enterOid_index_clause(PlSqlParser.Oid_index_clauseContext var1);

   void exitOid_index_clause(PlSqlParser.Oid_index_clauseContext var1);

   void enterOid_clause(PlSqlParser.Oid_clauseContext var1);

   void exitOid_clause(PlSqlParser.Oid_clauseContext var1);

   void enterObject_properties(PlSqlParser.Object_propertiesContext var1);

   void exitObject_properties(PlSqlParser.Object_propertiesContext var1);

   void enterObject_table_substitution(PlSqlParser.Object_table_substitutionContext var1);

   void exitObject_table_substitution(PlSqlParser.Object_table_substitutionContext var1);

   void enterRelational_table(PlSqlParser.Relational_tableContext var1);

   void exitRelational_table(PlSqlParser.Relational_tableContext var1);

   void enterRelational_property(PlSqlParser.Relational_propertyContext var1);

   void exitRelational_property(PlSqlParser.Relational_propertyContext var1);

   void enterTable_partitioning_clauses(PlSqlParser.Table_partitioning_clausesContext var1);

   void exitTable_partitioning_clauses(PlSqlParser.Table_partitioning_clausesContext var1);

   void enterRange_partitions(PlSqlParser.Range_partitionsContext var1);

   void exitRange_partitions(PlSqlParser.Range_partitionsContext var1);

   void enterList_partitions(PlSqlParser.List_partitionsContext var1);

   void exitList_partitions(PlSqlParser.List_partitionsContext var1);

   void enterHash_partitions(PlSqlParser.Hash_partitionsContext var1);

   void exitHash_partitions(PlSqlParser.Hash_partitionsContext var1);

   void enterIndividual_hash_partitions(PlSqlParser.Individual_hash_partitionsContext var1);

   void exitIndividual_hash_partitions(PlSqlParser.Individual_hash_partitionsContext var1);

   void enterHash_partitions_by_quantity(PlSqlParser.Hash_partitions_by_quantityContext var1);

   void exitHash_partitions_by_quantity(PlSqlParser.Hash_partitions_by_quantityContext var1);

   void enterHash_partition_quantity(PlSqlParser.Hash_partition_quantityContext var1);

   void exitHash_partition_quantity(PlSqlParser.Hash_partition_quantityContext var1);

   void enterComposite_range_partitions(PlSqlParser.Composite_range_partitionsContext var1);

   void exitComposite_range_partitions(PlSqlParser.Composite_range_partitionsContext var1);

   void enterComposite_list_partitions(PlSqlParser.Composite_list_partitionsContext var1);

   void exitComposite_list_partitions(PlSqlParser.Composite_list_partitionsContext var1);

   void enterComposite_hash_partitions(PlSqlParser.Composite_hash_partitionsContext var1);

   void exitComposite_hash_partitions(PlSqlParser.Composite_hash_partitionsContext var1);

   void enterReference_partitioning(PlSqlParser.Reference_partitioningContext var1);

   void exitReference_partitioning(PlSqlParser.Reference_partitioningContext var1);

   void enterReference_partition_desc(PlSqlParser.Reference_partition_descContext var1);

   void exitReference_partition_desc(PlSqlParser.Reference_partition_descContext var1);

   void enterSystem_partitioning(PlSqlParser.System_partitioningContext var1);

   void exitSystem_partitioning(PlSqlParser.System_partitioningContext var1);

   void enterRange_partition_desc(PlSqlParser.Range_partition_descContext var1);

   void exitRange_partition_desc(PlSqlParser.Range_partition_descContext var1);

   void enterList_partition_desc(PlSqlParser.List_partition_descContext var1);

   void exitList_partition_desc(PlSqlParser.List_partition_descContext var1);

   void enterSubpartition_template(PlSqlParser.Subpartition_templateContext var1);

   void exitSubpartition_template(PlSqlParser.Subpartition_templateContext var1);

   void enterHash_subpartition_quantity(PlSqlParser.Hash_subpartition_quantityContext var1);

   void exitHash_subpartition_quantity(PlSqlParser.Hash_subpartition_quantityContext var1);

   void enterSubpartition_by_range(PlSqlParser.Subpartition_by_rangeContext var1);

   void exitSubpartition_by_range(PlSqlParser.Subpartition_by_rangeContext var1);

   void enterSubpartition_by_list(PlSqlParser.Subpartition_by_listContext var1);

   void exitSubpartition_by_list(PlSqlParser.Subpartition_by_listContext var1);

   void enterSubpartition_by_hash(PlSqlParser.Subpartition_by_hashContext var1);

   void exitSubpartition_by_hash(PlSqlParser.Subpartition_by_hashContext var1);

   void enterSubpartition_name(PlSqlParser.Subpartition_nameContext var1);

   void exitSubpartition_name(PlSqlParser.Subpartition_nameContext var1);

   void enterRange_subpartition_desc(PlSqlParser.Range_subpartition_descContext var1);

   void exitRange_subpartition_desc(PlSqlParser.Range_subpartition_descContext var1);

   void enterList_subpartition_desc(PlSqlParser.List_subpartition_descContext var1);

   void exitList_subpartition_desc(PlSqlParser.List_subpartition_descContext var1);

   void enterIndividual_hash_subparts(PlSqlParser.Individual_hash_subpartsContext var1);

   void exitIndividual_hash_subparts(PlSqlParser.Individual_hash_subpartsContext var1);

   void enterHash_subparts_by_quantity(PlSqlParser.Hash_subparts_by_quantityContext var1);

   void exitHash_subparts_by_quantity(PlSqlParser.Hash_subparts_by_quantityContext var1);

   void enterRange_values_clause(PlSqlParser.Range_values_clauseContext var1);

   void exitRange_values_clause(PlSqlParser.Range_values_clauseContext var1);

   void enterList_values_clause(PlSqlParser.List_values_clauseContext var1);

   void exitList_values_clause(PlSqlParser.List_values_clauseContext var1);

   void enterTable_partition_description(PlSqlParser.Table_partition_descriptionContext var1);

   void exitTable_partition_description(PlSqlParser.Table_partition_descriptionContext var1);

   void enterPartitioning_storage_clause(PlSqlParser.Partitioning_storage_clauseContext var1);

   void exitPartitioning_storage_clause(PlSqlParser.Partitioning_storage_clauseContext var1);

   void enterLob_partitioning_storage(PlSqlParser.Lob_partitioning_storageContext var1);

   void exitLob_partitioning_storage(PlSqlParser.Lob_partitioning_storageContext var1);

   void enterDatatype_null_enable(PlSqlParser.Datatype_null_enableContext var1);

   void exitDatatype_null_enable(PlSqlParser.Datatype_null_enableContext var1);

   void enterSize_clause(PlSqlParser.Size_clauseContext var1);

   void exitSize_clause(PlSqlParser.Size_clauseContext var1);

   void enterTable_compression(PlSqlParser.Table_compressionContext var1);

   void exitTable_compression(PlSqlParser.Table_compressionContext var1);

   void enterPhysical_attributes_clause(PlSqlParser.Physical_attributes_clauseContext var1);

   void exitPhysical_attributes_clause(PlSqlParser.Physical_attributes_clauseContext var1);

   void enterStorage_clause(PlSqlParser.Storage_clauseContext var1);

   void exitStorage_clause(PlSqlParser.Storage_clauseContext var1);

   void enterDeferred_segment_creation(PlSqlParser.Deferred_segment_creationContext var1);

   void exitDeferred_segment_creation(PlSqlParser.Deferred_segment_creationContext var1);

   void enterSegment_attributes_clause(PlSqlParser.Segment_attributes_clauseContext var1);

   void exitSegment_attributes_clause(PlSqlParser.Segment_attributes_clauseContext var1);

   void enterPhysical_properties(PlSqlParser.Physical_propertiesContext var1);

   void exitPhysical_properties(PlSqlParser.Physical_propertiesContext var1);

   void enterOrganization(PlSqlParser.OrganizationContext var1);

   void exitOrganization(PlSqlParser.OrganizationContext var1);

   void enterString_to_discard(PlSqlParser.String_to_discardContext var1);

   void exitString_to_discard(PlSqlParser.String_to_discardContext var1);

   void enterRow_movement_clause(PlSqlParser.Row_movement_clauseContext var1);

   void exitRow_movement_clause(PlSqlParser.Row_movement_clauseContext var1);

   void enterFlashback_archive_clause(PlSqlParser.Flashback_archive_clauseContext var1);

   void exitFlashback_archive_clause(PlSqlParser.Flashback_archive_clauseContext var1);

   void enterLog_grp(PlSqlParser.Log_grpContext var1);

   void exitLog_grp(PlSqlParser.Log_grpContext var1);

   void enterSupplemental_table_logging(PlSqlParser.Supplemental_table_loggingContext var1);

   void exitSupplemental_table_logging(PlSqlParser.Supplemental_table_loggingContext var1);

   void enterSupplemental_log_grp_clause(PlSqlParser.Supplemental_log_grp_clauseContext var1);

   void exitSupplemental_log_grp_clause(PlSqlParser.Supplemental_log_grp_clauseContext var1);

   void enterSupplemental_id_key_clause(PlSqlParser.Supplemental_id_key_clauseContext var1);

   void exitSupplemental_id_key_clause(PlSqlParser.Supplemental_id_key_clauseContext var1);

   void enterAllocate_extent_clause(PlSqlParser.Allocate_extent_clauseContext var1);

   void exitAllocate_extent_clause(PlSqlParser.Allocate_extent_clauseContext var1);

   void enterDeallocate_unused_clause(PlSqlParser.Deallocate_unused_clauseContext var1);

   void exitDeallocate_unused_clause(PlSqlParser.Deallocate_unused_clauseContext var1);

   void enterShrink_clause(PlSqlParser.Shrink_clauseContext var1);

   void exitShrink_clause(PlSqlParser.Shrink_clauseContext var1);

   void enterRecords_per_block_clause(PlSqlParser.Records_per_block_clauseContext var1);

   void exitRecords_per_block_clause(PlSqlParser.Records_per_block_clauseContext var1);

   void enterUpgrade_table_clause(PlSqlParser.Upgrade_table_clauseContext var1);

   void exitUpgrade_table_clause(PlSqlParser.Upgrade_table_clauseContext var1);

   void enterTruncate_table(PlSqlParser.Truncate_tableContext var1);

   void exitTruncate_table(PlSqlParser.Truncate_tableContext var1);

   void enterDrop_table(PlSqlParser.Drop_tableContext var1);

   void exitDrop_table(PlSqlParser.Drop_tableContext var1);

   void enterDrop_view(PlSqlParser.Drop_viewContext var1);

   void exitDrop_view(PlSqlParser.Drop_viewContext var1);

   void enterComment_on_column(PlSqlParser.Comment_on_columnContext var1);

   void exitComment_on_column(PlSqlParser.Comment_on_columnContext var1);

   void enterEnable_or_disable(PlSqlParser.Enable_or_disableContext var1);

   void exitEnable_or_disable(PlSqlParser.Enable_or_disableContext var1);

   void enterAllow_or_disallow(PlSqlParser.Allow_or_disallowContext var1);

   void exitAllow_or_disallow(PlSqlParser.Allow_or_disallowContext var1);

   void enterCreate_synonym(PlSqlParser.Create_synonymContext var1);

   void exitCreate_synonym(PlSqlParser.Create_synonymContext var1);

   void enterComment_on_table(PlSqlParser.Comment_on_tableContext var1);

   void exitComment_on_table(PlSqlParser.Comment_on_tableContext var1);

   void enterComment_on_materialized(PlSqlParser.Comment_on_materializedContext var1);

   void exitComment_on_materialized(PlSqlParser.Comment_on_materializedContext var1);

   void enterAlter_cluster(PlSqlParser.Alter_clusterContext var1);

   void exitAlter_cluster(PlSqlParser.Alter_clusterContext var1);

   void enterCache_or_nocache(PlSqlParser.Cache_or_nocacheContext var1);

   void exitCache_or_nocache(PlSqlParser.Cache_or_nocacheContext var1);

   void enterDatabase_name(PlSqlParser.Database_nameContext var1);

   void exitDatabase_name(PlSqlParser.Database_nameContext var1);

   void enterAlter_database(PlSqlParser.Alter_databaseContext var1);

   void exitAlter_database(PlSqlParser.Alter_databaseContext var1);

   void enterStartup_clauses(PlSqlParser.Startup_clausesContext var1);

   void exitStartup_clauses(PlSqlParser.Startup_clausesContext var1);

   void enterResetlogs_or_noresetlogs(PlSqlParser.Resetlogs_or_noresetlogsContext var1);

   void exitResetlogs_or_noresetlogs(PlSqlParser.Resetlogs_or_noresetlogsContext var1);

   void enterUpgrade_or_downgrade(PlSqlParser.Upgrade_or_downgradeContext var1);

   void exitUpgrade_or_downgrade(PlSqlParser.Upgrade_or_downgradeContext var1);

   void enterRecovery_clauses(PlSqlParser.Recovery_clausesContext var1);

   void exitRecovery_clauses(PlSqlParser.Recovery_clausesContext var1);

   void enterBegin_or_end(PlSqlParser.Begin_or_endContext var1);

   void exitBegin_or_end(PlSqlParser.Begin_or_endContext var1);

   void enterGeneral_recovery(PlSqlParser.General_recoveryContext var1);

   void exitGeneral_recovery(PlSqlParser.General_recoveryContext var1);

   void enterFull_database_recovery(PlSqlParser.Full_database_recoveryContext var1);

   void exitFull_database_recovery(PlSqlParser.Full_database_recoveryContext var1);

   void enterPartial_database_recovery(PlSqlParser.Partial_database_recoveryContext var1);

   void exitPartial_database_recovery(PlSqlParser.Partial_database_recoveryContext var1);

   void enterPartial_database_recovery_10g(PlSqlParser.Partial_database_recovery_10gContext var1);

   void exitPartial_database_recovery_10g(PlSqlParser.Partial_database_recovery_10gContext var1);

   void enterManaged_standby_recovery(PlSqlParser.Managed_standby_recoveryContext var1);

   void exitManaged_standby_recovery(PlSqlParser.Managed_standby_recoveryContext var1);

   void enterDb_name(PlSqlParser.Db_nameContext var1);

   void exitDb_name(PlSqlParser.Db_nameContext var1);

   void enterDatabase_file_clauses(PlSqlParser.Database_file_clausesContext var1);

   void exitDatabase_file_clauses(PlSqlParser.Database_file_clausesContext var1);

   void enterCreate_datafile_clause(PlSqlParser.Create_datafile_clauseContext var1);

   void exitCreate_datafile_clause(PlSqlParser.Create_datafile_clauseContext var1);

   void enterAlter_datafile_clause(PlSqlParser.Alter_datafile_clauseContext var1);

   void exitAlter_datafile_clause(PlSqlParser.Alter_datafile_clauseContext var1);

   void enterAlter_tempfile_clause(PlSqlParser.Alter_tempfile_clauseContext var1);

   void exitAlter_tempfile_clause(PlSqlParser.Alter_tempfile_clauseContext var1);

   void enterLogfile_clauses(PlSqlParser.Logfile_clausesContext var1);

   void exitLogfile_clauses(PlSqlParser.Logfile_clausesContext var1);

   void enterAdd_logfile_clauses(PlSqlParser.Add_logfile_clausesContext var1);

   void exitAdd_logfile_clauses(PlSqlParser.Add_logfile_clausesContext var1);

   void enterLog_file_group(PlSqlParser.Log_file_groupContext var1);

   void exitLog_file_group(PlSqlParser.Log_file_groupContext var1);

   void enterDrop_logfile_clauses(PlSqlParser.Drop_logfile_clausesContext var1);

   void exitDrop_logfile_clauses(PlSqlParser.Drop_logfile_clausesContext var1);

   void enterSwitch_logfile_clause(PlSqlParser.Switch_logfile_clauseContext var1);

   void exitSwitch_logfile_clause(PlSqlParser.Switch_logfile_clauseContext var1);

   void enterSupplemental_db_logging(PlSqlParser.Supplemental_db_loggingContext var1);

   void exitSupplemental_db_logging(PlSqlParser.Supplemental_db_loggingContext var1);

   void enterAdd_or_drop(PlSqlParser.Add_or_dropContext var1);

   void exitAdd_or_drop(PlSqlParser.Add_or_dropContext var1);

   void enterSupplemental_plsql_clause(PlSqlParser.Supplemental_plsql_clauseContext var1);

   void exitSupplemental_plsql_clause(PlSqlParser.Supplemental_plsql_clauseContext var1);

   void enterLogfile_descriptor(PlSqlParser.Logfile_descriptorContext var1);

   void exitLogfile_descriptor(PlSqlParser.Logfile_descriptorContext var1);

   void enterControlfile_clauses(PlSqlParser.Controlfile_clausesContext var1);

   void exitControlfile_clauses(PlSqlParser.Controlfile_clausesContext var1);

   void enterTrace_file_clause(PlSqlParser.Trace_file_clauseContext var1);

   void exitTrace_file_clause(PlSqlParser.Trace_file_clauseContext var1);

   void enterStandby_database_clauses(PlSqlParser.Standby_database_clausesContext var1);

   void exitStandby_database_clauses(PlSqlParser.Standby_database_clausesContext var1);

   void enterActivate_standby_db_clause(PlSqlParser.Activate_standby_db_clauseContext var1);

   void exitActivate_standby_db_clause(PlSqlParser.Activate_standby_db_clauseContext var1);

   void enterMaximize_standby_db_clause(PlSqlParser.Maximize_standby_db_clauseContext var1);

   void exitMaximize_standby_db_clause(PlSqlParser.Maximize_standby_db_clauseContext var1);

   void enterRegister_logfile_clause(PlSqlParser.Register_logfile_clauseContext var1);

   void exitRegister_logfile_clause(PlSqlParser.Register_logfile_clauseContext var1);

   void enterCommit_switchover_clause(PlSqlParser.Commit_switchover_clauseContext var1);

   void exitCommit_switchover_clause(PlSqlParser.Commit_switchover_clauseContext var1);

   void enterStart_standby_clause(PlSqlParser.Start_standby_clauseContext var1);

   void exitStart_standby_clause(PlSqlParser.Start_standby_clauseContext var1);

   void enterStop_standby_clause(PlSqlParser.Stop_standby_clauseContext var1);

   void exitStop_standby_clause(PlSqlParser.Stop_standby_clauseContext var1);

   void enterConvert_database_clause(PlSqlParser.Convert_database_clauseContext var1);

   void exitConvert_database_clause(PlSqlParser.Convert_database_clauseContext var1);

   void enterDefault_settings_clause(PlSqlParser.Default_settings_clauseContext var1);

   void exitDefault_settings_clause(PlSqlParser.Default_settings_clauseContext var1);

   void enterSet_time_zone_clause(PlSqlParser.Set_time_zone_clauseContext var1);

   void exitSet_time_zone_clause(PlSqlParser.Set_time_zone_clauseContext var1);

   void enterInstance_clauses(PlSqlParser.Instance_clausesContext var1);

   void exitInstance_clauses(PlSqlParser.Instance_clausesContext var1);

   void enterSecurity_clause(PlSqlParser.Security_clauseContext var1);

   void exitSecurity_clause(PlSqlParser.Security_clauseContext var1);

   void enterDomain(PlSqlParser.DomainContext var1);

   void exitDomain(PlSqlParser.DomainContext var1);

   void enterDatabase(PlSqlParser.DatabaseContext var1);

   void exitDatabase(PlSqlParser.DatabaseContext var1);

   void enterEdition_name(PlSqlParser.Edition_nameContext var1);

   void exitEdition_name(PlSqlParser.Edition_nameContext var1);

   void enterFilenumber(PlSqlParser.FilenumberContext var1);

   void exitFilenumber(PlSqlParser.FilenumberContext var1);

   void enterFilename(PlSqlParser.FilenameContext var1);

   void exitFilename(PlSqlParser.FilenameContext var1);

   void enterAlter_table(PlSqlParser.Alter_tableContext var1);

   void exitAlter_table(PlSqlParser.Alter_tableContext var1);

   void enterAlter_table_properties(PlSqlParser.Alter_table_propertiesContext var1);

   void exitAlter_table_properties(PlSqlParser.Alter_table_propertiesContext var1);

   void enterAlter_table_partitioning(PlSqlParser.Alter_table_partitioningContext var1);

   void exitAlter_table_partitioning(PlSqlParser.Alter_table_partitioningContext var1);

   void enterAdd_table_partition(PlSqlParser.Add_table_partitionContext var1);

   void exitAdd_table_partition(PlSqlParser.Add_table_partitionContext var1);

   void enterDrop_table_partition(PlSqlParser.Drop_table_partitionContext var1);

   void exitDrop_table_partition(PlSqlParser.Drop_table_partitionContext var1);

   void enterMerge_table_partition(PlSqlParser.Merge_table_partitionContext var1);

   void exitMerge_table_partition(PlSqlParser.Merge_table_partitionContext var1);

   void enterModify_table_partition(PlSqlParser.Modify_table_partitionContext var1);

   void exitModify_table_partition(PlSqlParser.Modify_table_partitionContext var1);

   void enterSplit_table_partition(PlSqlParser.Split_table_partitionContext var1);

   void exitSplit_table_partition(PlSqlParser.Split_table_partitionContext var1);

   void enterTruncate_table_partition(PlSqlParser.Truncate_table_partitionContext var1);

   void exitTruncate_table_partition(PlSqlParser.Truncate_table_partitionContext var1);

   void enterExchange_table_partition(PlSqlParser.Exchange_table_partitionContext var1);

   void exitExchange_table_partition(PlSqlParser.Exchange_table_partitionContext var1);

   void enterCoalesce_table_partition(PlSqlParser.Coalesce_table_partitionContext var1);

   void exitCoalesce_table_partition(PlSqlParser.Coalesce_table_partitionContext var1);

   void enterAlter_interval_partition(PlSqlParser.Alter_interval_partitionContext var1);

   void exitAlter_interval_partition(PlSqlParser.Alter_interval_partitionContext var1);

   void enterPartition_extended_names(PlSqlParser.Partition_extended_namesContext var1);

   void exitPartition_extended_names(PlSqlParser.Partition_extended_namesContext var1);

   void enterSubpartition_extended_names(PlSqlParser.Subpartition_extended_namesContext var1);

   void exitSubpartition_extended_names(PlSqlParser.Subpartition_extended_namesContext var1);

   void enterAlter_table_properties_1(PlSqlParser.Alter_table_properties_1Context var1);

   void exitAlter_table_properties_1(PlSqlParser.Alter_table_properties_1Context var1);

   void enterAlter_iot_clauses(PlSqlParser.Alter_iot_clausesContext var1);

   void exitAlter_iot_clauses(PlSqlParser.Alter_iot_clausesContext var1);

   void enterAlter_mapping_table_clause(PlSqlParser.Alter_mapping_table_clauseContext var1);

   void exitAlter_mapping_table_clause(PlSqlParser.Alter_mapping_table_clauseContext var1);

   void enterAlter_overflow_clause(PlSqlParser.Alter_overflow_clauseContext var1);

   void exitAlter_overflow_clause(PlSqlParser.Alter_overflow_clauseContext var1);

   void enterAdd_overflow_clause(PlSqlParser.Add_overflow_clauseContext var1);

   void exitAdd_overflow_clause(PlSqlParser.Add_overflow_clauseContext var1);

   void enterUpdate_index_clauses(PlSqlParser.Update_index_clausesContext var1);

   void exitUpdate_index_clauses(PlSqlParser.Update_index_clausesContext var1);

   void enterUpdate_global_index_clause(PlSqlParser.Update_global_index_clauseContext var1);

   void exitUpdate_global_index_clause(PlSqlParser.Update_global_index_clauseContext var1);

   void enterUpdate_all_indexes_clause(PlSqlParser.Update_all_indexes_clauseContext var1);

   void exitUpdate_all_indexes_clause(PlSqlParser.Update_all_indexes_clauseContext var1);

   void enterUpdate_all_indexes_index_clause(PlSqlParser.Update_all_indexes_index_clauseContext var1);

   void exitUpdate_all_indexes_index_clause(PlSqlParser.Update_all_indexes_index_clauseContext var1);

   void enterUpdate_index_partition(PlSqlParser.Update_index_partitionContext var1);

   void exitUpdate_index_partition(PlSqlParser.Update_index_partitionContext var1);

   void enterUpdate_index_subpartition(PlSqlParser.Update_index_subpartitionContext var1);

   void exitUpdate_index_subpartition(PlSqlParser.Update_index_subpartitionContext var1);

   void enterEnable_disable_clause(PlSqlParser.Enable_disable_clauseContext var1);

   void exitEnable_disable_clause(PlSqlParser.Enable_disable_clauseContext var1);

   void enterUsing_index_clause(PlSqlParser.Using_index_clauseContext var1);

   void exitUsing_index_clause(PlSqlParser.Using_index_clauseContext var1);

   void enterIndex_attributes(PlSqlParser.Index_attributesContext var1);

   void exitIndex_attributes(PlSqlParser.Index_attributesContext var1);

   void enterSort_or_nosort(PlSqlParser.Sort_or_nosortContext var1);

   void exitSort_or_nosort(PlSqlParser.Sort_or_nosortContext var1);

   void enterExceptions_clause(PlSqlParser.Exceptions_clauseContext var1);

   void exitExceptions_clause(PlSqlParser.Exceptions_clauseContext var1);

   void enterAlter_external_table(PlSqlParser.Alter_external_tableContext var1);

   void exitAlter_external_table(PlSqlParser.Alter_external_tableContext var1);

   void enterMove_table_clause(PlSqlParser.Move_table_clauseContext var1);

   void exitMove_table_clause(PlSqlParser.Move_table_clauseContext var1);

   void enterIndex_org_table_clause(PlSqlParser.Index_org_table_clauseContext var1);

   void exitIndex_org_table_clause(PlSqlParser.Index_org_table_clauseContext var1);

   void enterMapping_table_clause(PlSqlParser.Mapping_table_clauseContext var1);

   void exitMapping_table_clause(PlSqlParser.Mapping_table_clauseContext var1);

   void enterKey_compression(PlSqlParser.Key_compressionContext var1);

   void exitKey_compression(PlSqlParser.Key_compressionContext var1);

   void enterIndex_org_overflow_clause(PlSqlParser.Index_org_overflow_clauseContext var1);

   void exitIndex_org_overflow_clause(PlSqlParser.Index_org_overflow_clauseContext var1);

   void enterColumn_clauses(PlSqlParser.Column_clausesContext var1);

   void exitColumn_clauses(PlSqlParser.Column_clausesContext var1);

   void enterModify_collection_retrieval(PlSqlParser.Modify_collection_retrievalContext var1);

   void exitModify_collection_retrieval(PlSqlParser.Modify_collection_retrievalContext var1);

   void enterCollection_item(PlSqlParser.Collection_itemContext var1);

   void exitCollection_item(PlSqlParser.Collection_itemContext var1);

   void enterRename_column_clause(PlSqlParser.Rename_column_clauseContext var1);

   void exitRename_column_clause(PlSqlParser.Rename_column_clauseContext var1);

   void enterOld_column_name(PlSqlParser.Old_column_nameContext var1);

   void exitOld_column_name(PlSqlParser.Old_column_nameContext var1);

   void enterNew_column_name(PlSqlParser.New_column_nameContext var1);

   void exitNew_column_name(PlSqlParser.New_column_nameContext var1);

   void enterAdd_modify_drop_column_clauses(PlSqlParser.Add_modify_drop_column_clausesContext var1);

   void exitAdd_modify_drop_column_clauses(PlSqlParser.Add_modify_drop_column_clausesContext var1);

   void enterDrop_column_clause(PlSqlParser.Drop_column_clauseContext var1);

   void exitDrop_column_clause(PlSqlParser.Drop_column_clauseContext var1);

   void enterModify_column_clauses(PlSqlParser.Modify_column_clausesContext var1);

   void exitModify_column_clauses(PlSqlParser.Modify_column_clausesContext var1);

   void enterModify_col_properties(PlSqlParser.Modify_col_propertiesContext var1);

   void exitModify_col_properties(PlSqlParser.Modify_col_propertiesContext var1);

   void enterModify_col_substitutable(PlSqlParser.Modify_col_substitutableContext var1);

   void exitModify_col_substitutable(PlSqlParser.Modify_col_substitutableContext var1);

   void enterAdd_column_clause(PlSqlParser.Add_column_clauseContext var1);

   void exitAdd_column_clause(PlSqlParser.Add_column_clauseContext var1);

   void enterAlter_varray_col_properties(PlSqlParser.Alter_varray_col_propertiesContext var1);

   void exitAlter_varray_col_properties(PlSqlParser.Alter_varray_col_propertiesContext var1);

   void enterVarray_col_properties(PlSqlParser.Varray_col_propertiesContext var1);

   void exitVarray_col_properties(PlSqlParser.Varray_col_propertiesContext var1);

   void enterVarray_storage_clause(PlSqlParser.Varray_storage_clauseContext var1);

   void exitVarray_storage_clause(PlSqlParser.Varray_storage_clauseContext var1);

   void enterLob_segname(PlSqlParser.Lob_segnameContext var1);

   void exitLob_segname(PlSqlParser.Lob_segnameContext var1);

   void enterLob_item(PlSqlParser.Lob_itemContext var1);

   void exitLob_item(PlSqlParser.Lob_itemContext var1);

   void enterLob_storage_parameters(PlSqlParser.Lob_storage_parametersContext var1);

   void exitLob_storage_parameters(PlSqlParser.Lob_storage_parametersContext var1);

   void enterLob_storage_clause(PlSqlParser.Lob_storage_clauseContext var1);

   void exitLob_storage_clause(PlSqlParser.Lob_storage_clauseContext var1);

   void enterModify_lob_storage_clause(PlSqlParser.Modify_lob_storage_clauseContext var1);

   void exitModify_lob_storage_clause(PlSqlParser.Modify_lob_storage_clauseContext var1);

   void enterModify_lob_parameters(PlSqlParser.Modify_lob_parametersContext var1);

   void exitModify_lob_parameters(PlSqlParser.Modify_lob_parametersContext var1);

   void enterLob_parameters(PlSqlParser.Lob_parametersContext var1);

   void exitLob_parameters(PlSqlParser.Lob_parametersContext var1);

   void enterLob_deduplicate_clause(PlSqlParser.Lob_deduplicate_clauseContext var1);

   void exitLob_deduplicate_clause(PlSqlParser.Lob_deduplicate_clauseContext var1);

   void enterLob_compression_clause(PlSqlParser.Lob_compression_clauseContext var1);

   void exitLob_compression_clause(PlSqlParser.Lob_compression_clauseContext var1);

   void enterLob_retention_clause(PlSqlParser.Lob_retention_clauseContext var1);

   void exitLob_retention_clause(PlSqlParser.Lob_retention_clauseContext var1);

   void enterEncryption_spec(PlSqlParser.Encryption_specContext var1);

   void exitEncryption_spec(PlSqlParser.Encryption_specContext var1);

   void enterTablespace(PlSqlParser.TablespaceContext var1);

   void exitTablespace(PlSqlParser.TablespaceContext var1);

   void enterVarray_item(PlSqlParser.Varray_itemContext var1);

   void exitVarray_item(PlSqlParser.Varray_itemContext var1);

   void enterColumn_properties(PlSqlParser.Column_propertiesContext var1);

   void exitColumn_properties(PlSqlParser.Column_propertiesContext var1);

   void enterPeriod_definition(PlSqlParser.Period_definitionContext var1);

   void exitPeriod_definition(PlSqlParser.Period_definitionContext var1);

   void enterStart_time_column(PlSqlParser.Start_time_columnContext var1);

   void exitStart_time_column(PlSqlParser.Start_time_columnContext var1);

   void enterEnd_time_column(PlSqlParser.End_time_columnContext var1);

   void exitEnd_time_column(PlSqlParser.End_time_columnContext var1);

   void enterColumn_definition(PlSqlParser.Column_definitionContext var1);

   void exitColumn_definition(PlSqlParser.Column_definitionContext var1);

   void enterVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext var1);

   void exitVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext var1);

   void enterVirtual_statistics_column_definition(PlSqlParser.Virtual_statistics_column_definitionContext var1);

   void exitVirtual_statistics_column_definition(PlSqlParser.Virtual_statistics_column_definitionContext var1);

   void enterAutogenerated_sequence_definition(PlSqlParser.Autogenerated_sequence_definitionContext var1);

   void exitAutogenerated_sequence_definition(PlSqlParser.Autogenerated_sequence_definitionContext var1);

   void enterOut_of_line_part_storage(PlSqlParser.Out_of_line_part_storageContext var1);

   void exitOut_of_line_part_storage(PlSqlParser.Out_of_line_part_storageContext var1);

   void enterNested_table_col_properties(PlSqlParser.Nested_table_col_propertiesContext var1);

   void exitNested_table_col_properties(PlSqlParser.Nested_table_col_propertiesContext var1);

   void enterNested_item(PlSqlParser.Nested_itemContext var1);

   void exitNested_item(PlSqlParser.Nested_itemContext var1);

   void enterSubstitutable_column_clause(PlSqlParser.Substitutable_column_clauseContext var1);

   void exitSubstitutable_column_clause(PlSqlParser.Substitutable_column_clauseContext var1);

   void enterPartition_name(PlSqlParser.Partition_nameContext var1);

   void exitPartition_name(PlSqlParser.Partition_nameContext var1);

   void enterSupplemental_logging_props(PlSqlParser.Supplemental_logging_propsContext var1);

   void exitSupplemental_logging_props(PlSqlParser.Supplemental_logging_propsContext var1);

   void enterColumn_or_attribute(PlSqlParser.Column_or_attributeContext var1);

   void exitColumn_or_attribute(PlSqlParser.Column_or_attributeContext var1);

   void enterObject_type_col_properties(PlSqlParser.Object_type_col_propertiesContext var1);

   void exitObject_type_col_properties(PlSqlParser.Object_type_col_propertiesContext var1);

   void enterConstraint_clauses(PlSqlParser.Constraint_clausesContext var1);

   void exitConstraint_clauses(PlSqlParser.Constraint_clausesContext var1);

   void enterOld_constraint_name(PlSqlParser.Old_constraint_nameContext var1);

   void exitOld_constraint_name(PlSqlParser.Old_constraint_nameContext var1);

   void enterNew_constraint_name(PlSqlParser.New_constraint_nameContext var1);

   void exitNew_constraint_name(PlSqlParser.New_constraint_nameContext var1);

   void enterDrop_constraint_clause(PlSqlParser.Drop_constraint_clauseContext var1);

   void exitDrop_constraint_clause(PlSqlParser.Drop_constraint_clauseContext var1);

   void enterDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext var1);

   void exitDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext var1);

   void enterAdd_constraint(PlSqlParser.Add_constraintContext var1);

   void exitAdd_constraint(PlSqlParser.Add_constraintContext var1);

   void enterAdd_constraint_clause(PlSqlParser.Add_constraint_clauseContext var1);

   void exitAdd_constraint_clause(PlSqlParser.Add_constraint_clauseContext var1);

   void enterCheck_constraint(PlSqlParser.Check_constraintContext var1);

   void exitCheck_constraint(PlSqlParser.Check_constraintContext var1);

   void enterDrop_constraint(PlSqlParser.Drop_constraintContext var1);

   void exitDrop_constraint(PlSqlParser.Drop_constraintContext var1);

   void enterEnable_constraint(PlSqlParser.Enable_constraintContext var1);

   void exitEnable_constraint(PlSqlParser.Enable_constraintContext var1);

   void enterDisable_constraint(PlSqlParser.Disable_constraintContext var1);

   void exitDisable_constraint(PlSqlParser.Disable_constraintContext var1);

   void enterForeign_key_clause(PlSqlParser.Foreign_key_clauseContext var1);

   void exitForeign_key_clause(PlSqlParser.Foreign_key_clauseContext var1);

   void enterReferences_clause(PlSqlParser.References_clauseContext var1);

   void exitReferences_clause(PlSqlParser.References_clauseContext var1);

   void enterOn_delete_clause(PlSqlParser.On_delete_clauseContext var1);

   void exitOn_delete_clause(PlSqlParser.On_delete_clauseContext var1);

   void enterUnique_key_clause(PlSqlParser.Unique_key_clauseContext var1);

   void exitUnique_key_clause(PlSqlParser.Unique_key_clauseContext var1);

   void enterPrimary_key_clause(PlSqlParser.Primary_key_clauseContext var1);

   void exitPrimary_key_clause(PlSqlParser.Primary_key_clauseContext var1);

   void enterAnonymous_block(PlSqlParser.Anonymous_blockContext var1);

   void exitAnonymous_block(PlSqlParser.Anonymous_blockContext var1);

   void enterInvoker_rights_clause(PlSqlParser.Invoker_rights_clauseContext var1);

   void exitInvoker_rights_clause(PlSqlParser.Invoker_rights_clauseContext var1);

   void enterCall_spec(PlSqlParser.Call_specContext var1);

   void exitCall_spec(PlSqlParser.Call_specContext var1);

   void enterJava_spec(PlSqlParser.Java_specContext var1);

   void exitJava_spec(PlSqlParser.Java_specContext var1);

   void enterC_spec(PlSqlParser.C_specContext var1);

   void exitC_spec(PlSqlParser.C_specContext var1);

   void enterC_agent_in_clause(PlSqlParser.C_agent_in_clauseContext var1);

   void exitC_agent_in_clause(PlSqlParser.C_agent_in_clauseContext var1);

   void enterC_parameters_clause(PlSqlParser.C_parameters_clauseContext var1);

   void exitC_parameters_clause(PlSqlParser.C_parameters_clauseContext var1);

   void enterParameter(PlSqlParser.ParameterContext var1);

   void exitParameter(PlSqlParser.ParameterContext var1);

   void enterDefault_value_part(PlSqlParser.Default_value_partContext var1);

   void exitDefault_value_part(PlSqlParser.Default_value_partContext var1);

   void enterSeq_of_declare_specs(PlSqlParser.Seq_of_declare_specsContext var1);

   void exitSeq_of_declare_specs(PlSqlParser.Seq_of_declare_specsContext var1);

   void enterDeclare_spec(PlSqlParser.Declare_specContext var1);

   void exitDeclare_spec(PlSqlParser.Declare_specContext var1);

   void enterVariable_declaration(PlSqlParser.Variable_declarationContext var1);

   void exitVariable_declaration(PlSqlParser.Variable_declarationContext var1);

   void enterSubtype_declaration(PlSqlParser.Subtype_declarationContext var1);

   void exitSubtype_declaration(PlSqlParser.Subtype_declarationContext var1);

   void enterCursor_declaration(PlSqlParser.Cursor_declarationContext var1);

   void exitCursor_declaration(PlSqlParser.Cursor_declarationContext var1);

   void enterParameter_spec(PlSqlParser.Parameter_specContext var1);

   void exitParameter_spec(PlSqlParser.Parameter_specContext var1);

   void enterException_declaration(PlSqlParser.Exception_declarationContext var1);

   void exitException_declaration(PlSqlParser.Exception_declarationContext var1);

   void enterPragma_declaration(PlSqlParser.Pragma_declarationContext var1);

   void exitPragma_declaration(PlSqlParser.Pragma_declarationContext var1);

   void enterRecord_type_def(PlSqlParser.Record_type_defContext var1);

   void exitRecord_type_def(PlSqlParser.Record_type_defContext var1);

   void enterField_spec(PlSqlParser.Field_specContext var1);

   void exitField_spec(PlSqlParser.Field_specContext var1);

   void enterRef_cursor_type_def(PlSqlParser.Ref_cursor_type_defContext var1);

   void exitRef_cursor_type_def(PlSqlParser.Ref_cursor_type_defContext var1);

   void enterType_declaration(PlSqlParser.Type_declarationContext var1);

   void exitType_declaration(PlSqlParser.Type_declarationContext var1);

   void enterTable_type_def(PlSqlParser.Table_type_defContext var1);

   void exitTable_type_def(PlSqlParser.Table_type_defContext var1);

   void enterTable_indexed_by_part(PlSqlParser.Table_indexed_by_partContext var1);

   void exitTable_indexed_by_part(PlSqlParser.Table_indexed_by_partContext var1);

   void enterVarray_type_def(PlSqlParser.Varray_type_defContext var1);

   void exitVarray_type_def(PlSqlParser.Varray_type_defContext var1);

   void enterSeq_of_statements(PlSqlParser.Seq_of_statementsContext var1);

   void exitSeq_of_statements(PlSqlParser.Seq_of_statementsContext var1);

   void enterLabel_declaration(PlSqlParser.Label_declarationContext var1);

   void exitLabel_declaration(PlSqlParser.Label_declarationContext var1);

   void enterStatement(PlSqlParser.StatementContext var1);

   void exitStatement(PlSqlParser.StatementContext var1);

   void enterSwallow_to_semi(PlSqlParser.Swallow_to_semiContext var1);

   void exitSwallow_to_semi(PlSqlParser.Swallow_to_semiContext var1);

   void enterAssignment_statement(PlSqlParser.Assignment_statementContext var1);

   void exitAssignment_statement(PlSqlParser.Assignment_statementContext var1);

   void enterContinue_statement(PlSqlParser.Continue_statementContext var1);

   void exitContinue_statement(PlSqlParser.Continue_statementContext var1);

   void enterExit_statement(PlSqlParser.Exit_statementContext var1);

   void exitExit_statement(PlSqlParser.Exit_statementContext var1);

   void enterGoto_statement(PlSqlParser.Goto_statementContext var1);

   void exitGoto_statement(PlSqlParser.Goto_statementContext var1);

   void enterIf_statement(PlSqlParser.If_statementContext var1);

   void exitIf_statement(PlSqlParser.If_statementContext var1);

   void enterElsif_part(PlSqlParser.Elsif_partContext var1);

   void exitElsif_part(PlSqlParser.Elsif_partContext var1);

   void enterElse_part(PlSqlParser.Else_partContext var1);

   void exitElse_part(PlSqlParser.Else_partContext var1);

   void enterLoop_statement(PlSqlParser.Loop_statementContext var1);

   void exitLoop_statement(PlSqlParser.Loop_statementContext var1);

   void enterCursor_loop_param(PlSqlParser.Cursor_loop_paramContext var1);

   void exitCursor_loop_param(PlSqlParser.Cursor_loop_paramContext var1);

   void enterForall_statement(PlSqlParser.Forall_statementContext var1);

   void exitForall_statement(PlSqlParser.Forall_statementContext var1);

   void enterBounds_clause(PlSqlParser.Bounds_clauseContext var1);

   void exitBounds_clause(PlSqlParser.Bounds_clauseContext var1);

   void enterBetween_bound(PlSqlParser.Between_boundContext var1);

   void exitBetween_bound(PlSqlParser.Between_boundContext var1);

   void enterLower_bound(PlSqlParser.Lower_boundContext var1);

   void exitLower_bound(PlSqlParser.Lower_boundContext var1);

   void enterUpper_bound(PlSqlParser.Upper_boundContext var1);

   void exitUpper_bound(PlSqlParser.Upper_boundContext var1);

   void enterNull_statement(PlSqlParser.Null_statementContext var1);

   void exitNull_statement(PlSqlParser.Null_statementContext var1);

   void enterRaise_statement(PlSqlParser.Raise_statementContext var1);

   void exitRaise_statement(PlSqlParser.Raise_statementContext var1);

   void enterReturn_statement(PlSqlParser.Return_statementContext var1);

   void exitReturn_statement(PlSqlParser.Return_statementContext var1);

   void enterFunction_call(PlSqlParser.Function_callContext var1);

   void exitFunction_call(PlSqlParser.Function_callContext var1);

   void enterProcedure_call(PlSqlParser.Procedure_callContext var1);

   void exitProcedure_call(PlSqlParser.Procedure_callContext var1);

   void enterPipe_row_statement(PlSqlParser.Pipe_row_statementContext var1);

   void exitPipe_row_statement(PlSqlParser.Pipe_row_statementContext var1);

   void enterBody(PlSqlParser.BodyContext var1);

   void exitBody(PlSqlParser.BodyContext var1);

   void enterException_handler(PlSqlParser.Exception_handlerContext var1);

   void exitException_handler(PlSqlParser.Exception_handlerContext var1);

   void enterTrigger_block(PlSqlParser.Trigger_blockContext var1);

   void exitTrigger_block(PlSqlParser.Trigger_blockContext var1);

   void enterBlock(PlSqlParser.BlockContext var1);

   void exitBlock(PlSqlParser.BlockContext var1);

   void enterSql_statement(PlSqlParser.Sql_statementContext var1);

   void exitSql_statement(PlSqlParser.Sql_statementContext var1);

   void enterExecute_immediate(PlSqlParser.Execute_immediateContext var1);

   void exitExecute_immediate(PlSqlParser.Execute_immediateContext var1);

   void enterDynamic_returning_clause(PlSqlParser.Dynamic_returning_clauseContext var1);

   void exitDynamic_returning_clause(PlSqlParser.Dynamic_returning_clauseContext var1);

   void enterData_manipulation_language_statements(PlSqlParser.Data_manipulation_language_statementsContext var1);

   void exitData_manipulation_language_statements(PlSqlParser.Data_manipulation_language_statementsContext var1);

   void enterCursor_manipulation_statements(PlSqlParser.Cursor_manipulation_statementsContext var1);

   void exitCursor_manipulation_statements(PlSqlParser.Cursor_manipulation_statementsContext var1);

   void enterClose_statement(PlSqlParser.Close_statementContext var1);

   void exitClose_statement(PlSqlParser.Close_statementContext var1);

   void enterOpen_statement(PlSqlParser.Open_statementContext var1);

   void exitOpen_statement(PlSqlParser.Open_statementContext var1);

   void enterFetch_statement(PlSqlParser.Fetch_statementContext var1);

   void exitFetch_statement(PlSqlParser.Fetch_statementContext var1);

   void enterOpen_for_statement(PlSqlParser.Open_for_statementContext var1);

   void exitOpen_for_statement(PlSqlParser.Open_for_statementContext var1);

   void enterTransaction_control_statements(PlSqlParser.Transaction_control_statementsContext var1);

   void exitTransaction_control_statements(PlSqlParser.Transaction_control_statementsContext var1);

   void enterSet_transaction_command(PlSqlParser.Set_transaction_commandContext var1);

   void exitSet_transaction_command(PlSqlParser.Set_transaction_commandContext var1);

   void enterSet_constraint_command(PlSqlParser.Set_constraint_commandContext var1);

   void exitSet_constraint_command(PlSqlParser.Set_constraint_commandContext var1);

   void enterCommit_statement(PlSqlParser.Commit_statementContext var1);

   void exitCommit_statement(PlSqlParser.Commit_statementContext var1);

   void enterWrite_clause(PlSqlParser.Write_clauseContext var1);

   void exitWrite_clause(PlSqlParser.Write_clauseContext var1);

   void enterRollback_statement(PlSqlParser.Rollback_statementContext var1);

   void exitRollback_statement(PlSqlParser.Rollback_statementContext var1);

   void enterSavepoint_statement(PlSqlParser.Savepoint_statementContext var1);

   void exitSavepoint_statement(PlSqlParser.Savepoint_statementContext var1);

   void enterExplain_statement(PlSqlParser.Explain_statementContext var1);

   void exitExplain_statement(PlSqlParser.Explain_statementContext var1);

   void enterSelect_only_statement(PlSqlParser.Select_only_statementContext var1);

   void exitSelect_only_statement(PlSqlParser.Select_only_statementContext var1);

   void enterSelect_statement(PlSqlParser.Select_statementContext var1);

   void exitSelect_statement(PlSqlParser.Select_statementContext var1);

   void enterSubquery_factoring_clause(PlSqlParser.Subquery_factoring_clauseContext var1);

   void exitSubquery_factoring_clause(PlSqlParser.Subquery_factoring_clauseContext var1);

   void enterFactoring_element(PlSqlParser.Factoring_elementContext var1);

   void exitFactoring_element(PlSqlParser.Factoring_elementContext var1);

   void enterSearch_clause(PlSqlParser.Search_clauseContext var1);

   void exitSearch_clause(PlSqlParser.Search_clauseContext var1);

   void enterCycle_clause(PlSqlParser.Cycle_clauseContext var1);

   void exitCycle_clause(PlSqlParser.Cycle_clauseContext var1);

   void enterSubquery(PlSqlParser.SubqueryContext var1);

   void exitSubquery(PlSqlParser.SubqueryContext var1);

   void enterSubquery_basic_elements(PlSqlParser.Subquery_basic_elementsContext var1);

   void exitSubquery_basic_elements(PlSqlParser.Subquery_basic_elementsContext var1);

   void enterSubquery_operation_part(PlSqlParser.Subquery_operation_partContext var1);

   void exitSubquery_operation_part(PlSqlParser.Subquery_operation_partContext var1);

   void enterQuery_block(PlSqlParser.Query_blockContext var1);

   void exitQuery_block(PlSqlParser.Query_blockContext var1);

   void enterSelected_list(PlSqlParser.Selected_listContext var1);

   void exitSelected_list(PlSqlParser.Selected_listContext var1);

   void enterFrom_clause(PlSqlParser.From_clauseContext var1);

   void exitFrom_clause(PlSqlParser.From_clauseContext var1);

   void enterSelect_list_elements(PlSqlParser.Select_list_elementsContext var1);

   void exitSelect_list_elements(PlSqlParser.Select_list_elementsContext var1);

   void enterTable_ref_list(PlSqlParser.Table_ref_listContext var1);

   void exitTable_ref_list(PlSqlParser.Table_ref_listContext var1);

   void enterTable_ref(PlSqlParser.Table_refContext var1);

   void exitTable_ref(PlSqlParser.Table_refContext var1);

   void enterTable_ref_aux(PlSqlParser.Table_ref_auxContext var1);

   void exitTable_ref_aux(PlSqlParser.Table_ref_auxContext var1);

   void enterTable_ref_aux_internal_one(PlSqlParser.Table_ref_aux_internal_oneContext var1);

   void exitTable_ref_aux_internal_one(PlSqlParser.Table_ref_aux_internal_oneContext var1);

   void enterTable_ref_aux_internal_two(PlSqlParser.Table_ref_aux_internal_twoContext var1);

   void exitTable_ref_aux_internal_two(PlSqlParser.Table_ref_aux_internal_twoContext var1);

   void enterTable_ref_aux_internal_three(PlSqlParser.Table_ref_aux_internal_threeContext var1);

   void exitTable_ref_aux_internal_three(PlSqlParser.Table_ref_aux_internal_threeContext var1);

   void enterJoin_clause(PlSqlParser.Join_clauseContext var1);

   void exitJoin_clause(PlSqlParser.Join_clauseContext var1);

   void enterJoin_on_part(PlSqlParser.Join_on_partContext var1);

   void exitJoin_on_part(PlSqlParser.Join_on_partContext var1);

   void enterJoin_using_part(PlSqlParser.Join_using_partContext var1);

   void exitJoin_using_part(PlSqlParser.Join_using_partContext var1);

   void enterOuter_join_type(PlSqlParser.Outer_join_typeContext var1);

   void exitOuter_join_type(PlSqlParser.Outer_join_typeContext var1);

   void enterQuery_partition_clause(PlSqlParser.Query_partition_clauseContext var1);

   void exitQuery_partition_clause(PlSqlParser.Query_partition_clauseContext var1);

   void enterFlashback_query_clause(PlSqlParser.Flashback_query_clauseContext var1);

   void exitFlashback_query_clause(PlSqlParser.Flashback_query_clauseContext var1);

   void enterPivot_clause(PlSqlParser.Pivot_clauseContext var1);

   void exitPivot_clause(PlSqlParser.Pivot_clauseContext var1);

   void enterPivot_element(PlSqlParser.Pivot_elementContext var1);

   void exitPivot_element(PlSqlParser.Pivot_elementContext var1);

   void enterPivot_for_clause(PlSqlParser.Pivot_for_clauseContext var1);

   void exitPivot_for_clause(PlSqlParser.Pivot_for_clauseContext var1);

   void enterPivot_in_clause(PlSqlParser.Pivot_in_clauseContext var1);

   void exitPivot_in_clause(PlSqlParser.Pivot_in_clauseContext var1);

   void enterPivot_in_clause_element(PlSqlParser.Pivot_in_clause_elementContext var1);

   void exitPivot_in_clause_element(PlSqlParser.Pivot_in_clause_elementContext var1);

   void enterPivot_in_clause_elements(PlSqlParser.Pivot_in_clause_elementsContext var1);

   void exitPivot_in_clause_elements(PlSqlParser.Pivot_in_clause_elementsContext var1);

   void enterUnpivot_clause(PlSqlParser.Unpivot_clauseContext var1);

   void exitUnpivot_clause(PlSqlParser.Unpivot_clauseContext var1);

   void enterUnpivot_in_clause(PlSqlParser.Unpivot_in_clauseContext var1);

   void exitUnpivot_in_clause(PlSqlParser.Unpivot_in_clauseContext var1);

   void enterUnpivot_in_elements(PlSqlParser.Unpivot_in_elementsContext var1);

   void exitUnpivot_in_elements(PlSqlParser.Unpivot_in_elementsContext var1);

   void enterHierarchical_query_clause(PlSqlParser.Hierarchical_query_clauseContext var1);

   void exitHierarchical_query_clause(PlSqlParser.Hierarchical_query_clauseContext var1);

   void enterStart_part(PlSqlParser.Start_partContext var1);

   void exitStart_part(PlSqlParser.Start_partContext var1);

   void enterGroup_by_clause(PlSqlParser.Group_by_clauseContext var1);

   void exitGroup_by_clause(PlSqlParser.Group_by_clauseContext var1);

   void enterGroup_by_elements(PlSqlParser.Group_by_elementsContext var1);

   void exitGroup_by_elements(PlSqlParser.Group_by_elementsContext var1);

   void enterRollup_cube_clause(PlSqlParser.Rollup_cube_clauseContext var1);

   void exitRollup_cube_clause(PlSqlParser.Rollup_cube_clauseContext var1);

   void enterGrouping_sets_clause(PlSqlParser.Grouping_sets_clauseContext var1);

   void exitGrouping_sets_clause(PlSqlParser.Grouping_sets_clauseContext var1);

   void enterGrouping_sets_elements(PlSqlParser.Grouping_sets_elementsContext var1);

   void exitGrouping_sets_elements(PlSqlParser.Grouping_sets_elementsContext var1);

   void enterHaving_clause(PlSqlParser.Having_clauseContext var1);

   void exitHaving_clause(PlSqlParser.Having_clauseContext var1);

   void enterModel_clause(PlSqlParser.Model_clauseContext var1);

   void exitModel_clause(PlSqlParser.Model_clauseContext var1);

   void enterCell_reference_options(PlSqlParser.Cell_reference_optionsContext var1);

   void exitCell_reference_options(PlSqlParser.Cell_reference_optionsContext var1);

   void enterReturn_rows_clause(PlSqlParser.Return_rows_clauseContext var1);

   void exitReturn_rows_clause(PlSqlParser.Return_rows_clauseContext var1);

   void enterReference_model(PlSqlParser.Reference_modelContext var1);

   void exitReference_model(PlSqlParser.Reference_modelContext var1);

   void enterMain_model(PlSqlParser.Main_modelContext var1);

   void exitMain_model(PlSqlParser.Main_modelContext var1);

   void enterModel_column_clauses(PlSqlParser.Model_column_clausesContext var1);

   void exitModel_column_clauses(PlSqlParser.Model_column_clausesContext var1);

   void enterModel_column_partition_part(PlSqlParser.Model_column_partition_partContext var1);

   void exitModel_column_partition_part(PlSqlParser.Model_column_partition_partContext var1);

   void enterModel_column_list(PlSqlParser.Model_column_listContext var1);

   void exitModel_column_list(PlSqlParser.Model_column_listContext var1);

   void enterModel_column(PlSqlParser.Model_columnContext var1);

   void exitModel_column(PlSqlParser.Model_columnContext var1);

   void enterModel_rules_clause(PlSqlParser.Model_rules_clauseContext var1);

   void exitModel_rules_clause(PlSqlParser.Model_rules_clauseContext var1);

   void enterModel_rules_part(PlSqlParser.Model_rules_partContext var1);

   void exitModel_rules_part(PlSqlParser.Model_rules_partContext var1);

   void enterModel_rules_element(PlSqlParser.Model_rules_elementContext var1);

   void exitModel_rules_element(PlSqlParser.Model_rules_elementContext var1);

   void enterCell_assignment(PlSqlParser.Cell_assignmentContext var1);

   void exitCell_assignment(PlSqlParser.Cell_assignmentContext var1);

   void enterModel_iterate_clause(PlSqlParser.Model_iterate_clauseContext var1);

   void exitModel_iterate_clause(PlSqlParser.Model_iterate_clauseContext var1);

   void enterUntil_part(PlSqlParser.Until_partContext var1);

   void exitUntil_part(PlSqlParser.Until_partContext var1);

   void enterOrder_by_clause(PlSqlParser.Order_by_clauseContext var1);

   void exitOrder_by_clause(PlSqlParser.Order_by_clauseContext var1);

   void enterOrder_by_elements(PlSqlParser.Order_by_elementsContext var1);

   void exitOrder_by_elements(PlSqlParser.Order_by_elementsContext var1);

   void enterOffset_clause(PlSqlParser.Offset_clauseContext var1);

   void exitOffset_clause(PlSqlParser.Offset_clauseContext var1);

   void enterFetch_clause(PlSqlParser.Fetch_clauseContext var1);

   void exitFetch_clause(PlSqlParser.Fetch_clauseContext var1);

   void enterFor_update_clause(PlSqlParser.For_update_clauseContext var1);

   void exitFor_update_clause(PlSqlParser.For_update_clauseContext var1);

   void enterFor_update_of_part(PlSqlParser.For_update_of_partContext var1);

   void exitFor_update_of_part(PlSqlParser.For_update_of_partContext var1);

   void enterFor_update_options(PlSqlParser.For_update_optionsContext var1);

   void exitFor_update_options(PlSqlParser.For_update_optionsContext var1);

   void enterUpdate_statement(PlSqlParser.Update_statementContext var1);

   void exitUpdate_statement(PlSqlParser.Update_statementContext var1);

   void enterUpdate_set_clause(PlSqlParser.Update_set_clauseContext var1);

   void exitUpdate_set_clause(PlSqlParser.Update_set_clauseContext var1);

   void enterColumn_based_update_set_clause(PlSqlParser.Column_based_update_set_clauseContext var1);

   void exitColumn_based_update_set_clause(PlSqlParser.Column_based_update_set_clauseContext var1);

   void enterDelete_statement(PlSqlParser.Delete_statementContext var1);

   void exitDelete_statement(PlSqlParser.Delete_statementContext var1);

   void enterInsert_statement(PlSqlParser.Insert_statementContext var1);

   void exitInsert_statement(PlSqlParser.Insert_statementContext var1);

   void enterSingle_table_insert(PlSqlParser.Single_table_insertContext var1);

   void exitSingle_table_insert(PlSqlParser.Single_table_insertContext var1);

   void enterMulti_table_insert(PlSqlParser.Multi_table_insertContext var1);

   void exitMulti_table_insert(PlSqlParser.Multi_table_insertContext var1);

   void enterMulti_table_element(PlSqlParser.Multi_table_elementContext var1);

   void exitMulti_table_element(PlSqlParser.Multi_table_elementContext var1);

   void enterConditional_insert_clause(PlSqlParser.Conditional_insert_clauseContext var1);

   void exitConditional_insert_clause(PlSqlParser.Conditional_insert_clauseContext var1);

   void enterConditional_insert_when_part(PlSqlParser.Conditional_insert_when_partContext var1);

   void exitConditional_insert_when_part(PlSqlParser.Conditional_insert_when_partContext var1);

   void enterConditional_insert_else_part(PlSqlParser.Conditional_insert_else_partContext var1);

   void exitConditional_insert_else_part(PlSqlParser.Conditional_insert_else_partContext var1);

   void enterInsert_into_clause(PlSqlParser.Insert_into_clauseContext var1);

   void exitInsert_into_clause(PlSqlParser.Insert_into_clauseContext var1);

   void enterValues_clause(PlSqlParser.Values_clauseContext var1);

   void exitValues_clause(PlSqlParser.Values_clauseContext var1);

   void enterMerge_statement(PlSqlParser.Merge_statementContext var1);

   void exitMerge_statement(PlSqlParser.Merge_statementContext var1);

   void enterMerge_update_clause(PlSqlParser.Merge_update_clauseContext var1);

   void exitMerge_update_clause(PlSqlParser.Merge_update_clauseContext var1);

   void enterMerge_element(PlSqlParser.Merge_elementContext var1);

   void exitMerge_element(PlSqlParser.Merge_elementContext var1);

   void enterMerge_update_delete_part(PlSqlParser.Merge_update_delete_partContext var1);

   void exitMerge_update_delete_part(PlSqlParser.Merge_update_delete_partContext var1);

   void enterMerge_insert_clause(PlSqlParser.Merge_insert_clauseContext var1);

   void exitMerge_insert_clause(PlSqlParser.Merge_insert_clauseContext var1);

   void enterSelected_tableview(PlSqlParser.Selected_tableviewContext var1);

   void exitSelected_tableview(PlSqlParser.Selected_tableviewContext var1);

   void enterLock_table_statement(PlSqlParser.Lock_table_statementContext var1);

   void exitLock_table_statement(PlSqlParser.Lock_table_statementContext var1);

   void enterWait_nowait_part(PlSqlParser.Wait_nowait_partContext var1);

   void exitWait_nowait_part(PlSqlParser.Wait_nowait_partContext var1);

   void enterLock_table_element(PlSqlParser.Lock_table_elementContext var1);

   void exitLock_table_element(PlSqlParser.Lock_table_elementContext var1);

   void enterLock_mode(PlSqlParser.Lock_modeContext var1);

   void exitLock_mode(PlSqlParser.Lock_modeContext var1);

   void enterGeneral_table_ref(PlSqlParser.General_table_refContext var1);

   void exitGeneral_table_ref(PlSqlParser.General_table_refContext var1);

   void enterStatic_returning_clause(PlSqlParser.Static_returning_clauseContext var1);

   void exitStatic_returning_clause(PlSqlParser.Static_returning_clauseContext var1);

   void enterError_logging_clause(PlSqlParser.Error_logging_clauseContext var1);

   void exitError_logging_clause(PlSqlParser.Error_logging_clauseContext var1);

   void enterError_logging_into_part(PlSqlParser.Error_logging_into_partContext var1);

   void exitError_logging_into_part(PlSqlParser.Error_logging_into_partContext var1);

   void enterError_logging_reject_part(PlSqlParser.Error_logging_reject_partContext var1);

   void exitError_logging_reject_part(PlSqlParser.Error_logging_reject_partContext var1);

   void enterDml_table_expression_clause(PlSqlParser.Dml_table_expression_clauseContext var1);

   void exitDml_table_expression_clause(PlSqlParser.Dml_table_expression_clauseContext var1);

   void enterTable_collection_expression(PlSqlParser.Table_collection_expressionContext var1);

   void exitTable_collection_expression(PlSqlParser.Table_collection_expressionContext var1);

   void enterSubquery_restriction_clause(PlSqlParser.Subquery_restriction_clauseContext var1);

   void exitSubquery_restriction_clause(PlSqlParser.Subquery_restriction_clauseContext var1);

   void enterSample_clause(PlSqlParser.Sample_clauseContext var1);

   void exitSample_clause(PlSqlParser.Sample_clauseContext var1);

   void enterSeed_part(PlSqlParser.Seed_partContext var1);

   void exitSeed_part(PlSqlParser.Seed_partContext var1);

   void enterCondition(PlSqlParser.ConditionContext var1);

   void exitCondition(PlSqlParser.ConditionContext var1);

   void enterJson_condition(PlSqlParser.Json_conditionContext var1);

   void exitJson_condition(PlSqlParser.Json_conditionContext var1);

   void enterExpressions(PlSqlParser.ExpressionsContext var1);

   void exitExpressions(PlSqlParser.ExpressionsContext var1);

   void enterExpression(PlSqlParser.ExpressionContext var1);

   void exitExpression(PlSqlParser.ExpressionContext var1);

   void enterCursor_expression(PlSqlParser.Cursor_expressionContext var1);

   void exitCursor_expression(PlSqlParser.Cursor_expressionContext var1);

   void enterLogical_expression(PlSqlParser.Logical_expressionContext var1);

   void exitLogical_expression(PlSqlParser.Logical_expressionContext var1);

   void enterUnary_logical_expression(PlSqlParser.Unary_logical_expressionContext var1);

   void exitUnary_logical_expression(PlSqlParser.Unary_logical_expressionContext var1);

   void enterLogical_operation(PlSqlParser.Logical_operationContext var1);

   void exitLogical_operation(PlSqlParser.Logical_operationContext var1);

   void enterMultiset_expression(PlSqlParser.Multiset_expressionContext var1);

   void exitMultiset_expression(PlSqlParser.Multiset_expressionContext var1);

   void enterRelational_expression(PlSqlParser.Relational_expressionContext var1);

   void exitRelational_expression(PlSqlParser.Relational_expressionContext var1);

   void enterCompound_expression(PlSqlParser.Compound_expressionContext var1);

   void exitCompound_expression(PlSqlParser.Compound_expressionContext var1);

   void enterRelational_operator(PlSqlParser.Relational_operatorContext var1);

   void exitRelational_operator(PlSqlParser.Relational_operatorContext var1);

   void enterIn_elements(PlSqlParser.In_elementsContext var1);

   void exitIn_elements(PlSqlParser.In_elementsContext var1);

   void enterBetween_elements(PlSqlParser.Between_elementsContext var1);

   void exitBetween_elements(PlSqlParser.Between_elementsContext var1);

   void enterConcatenation(PlSqlParser.ConcatenationContext var1);

   void exitConcatenation(PlSqlParser.ConcatenationContext var1);

   void enterInterval_expression(PlSqlParser.Interval_expressionContext var1);

   void exitInterval_expression(PlSqlParser.Interval_expressionContext var1);

   void enterModel_expression(PlSqlParser.Model_expressionContext var1);

   void exitModel_expression(PlSqlParser.Model_expressionContext var1);

   void enterModel_expression_element(PlSqlParser.Model_expression_elementContext var1);

   void exitModel_expression_element(PlSqlParser.Model_expression_elementContext var1);

   void enterSingle_column_for_loop(PlSqlParser.Single_column_for_loopContext var1);

   void exitSingle_column_for_loop(PlSqlParser.Single_column_for_loopContext var1);

   void enterMulti_column_for_loop(PlSqlParser.Multi_column_for_loopContext var1);

   void exitMulti_column_for_loop(PlSqlParser.Multi_column_for_loopContext var1);

   void enterUnary_expression(PlSqlParser.Unary_expressionContext var1);

   void exitUnary_expression(PlSqlParser.Unary_expressionContext var1);

   void enterCase_statement(PlSqlParser.Case_statementContext var1);

   void exitCase_statement(PlSqlParser.Case_statementContext var1);

   void enterSimple_case_statement(PlSqlParser.Simple_case_statementContext var1);

   void exitSimple_case_statement(PlSqlParser.Simple_case_statementContext var1);

   void enterSimple_case_when_part(PlSqlParser.Simple_case_when_partContext var1);

   void exitSimple_case_when_part(PlSqlParser.Simple_case_when_partContext var1);

   void enterSearched_case_statement(PlSqlParser.Searched_case_statementContext var1);

   void exitSearched_case_statement(PlSqlParser.Searched_case_statementContext var1);

   void enterSearched_case_when_part(PlSqlParser.Searched_case_when_partContext var1);

   void exitSearched_case_when_part(PlSqlParser.Searched_case_when_partContext var1);

   void enterCase_else_part(PlSqlParser.Case_else_partContext var1);

   void exitCase_else_part(PlSqlParser.Case_else_partContext var1);

   void enterAtom(PlSqlParser.AtomContext var1);

   void exitAtom(PlSqlParser.AtomContext var1);

   void enterQuantified_expression(PlSqlParser.Quantified_expressionContext var1);

   void exitQuantified_expression(PlSqlParser.Quantified_expressionContext var1);

   void enterString_function(PlSqlParser.String_functionContext var1);

   void exitString_function(PlSqlParser.String_functionContext var1);

   void enterStandard_function(PlSqlParser.Standard_functionContext var1);

   void exitStandard_function(PlSqlParser.Standard_functionContext var1);

   void enterLiteral(PlSqlParser.LiteralContext var1);

   void exitLiteral(PlSqlParser.LiteralContext var1);

   void enterPartition_literal(PlSqlParser.Partition_literalContext var1);

   void exitPartition_literal(PlSqlParser.Partition_literalContext var1);

   void enterNumeric_function_wrapper(PlSqlParser.Numeric_function_wrapperContext var1);

   void exitNumeric_function_wrapper(PlSqlParser.Numeric_function_wrapperContext var1);

   void enterNumeric_function(PlSqlParser.Numeric_functionContext var1);

   void exitNumeric_function(PlSqlParser.Numeric_functionContext var1);

   void enterListagg_overflow_clause(PlSqlParser.Listagg_overflow_clauseContext var1);

   void exitListagg_overflow_clause(PlSqlParser.Listagg_overflow_clauseContext var1);

   void enterOther_function(PlSqlParser.Other_functionContext var1);

   void exitOther_function(PlSqlParser.Other_functionContext var1);

   void enterOver_clause_keyword(PlSqlParser.Over_clause_keywordContext var1);

   void exitOver_clause_keyword(PlSqlParser.Over_clause_keywordContext var1);

   void enterWithin_or_over_clause_keyword(PlSqlParser.Within_or_over_clause_keywordContext var1);

   void exitWithin_or_over_clause_keyword(PlSqlParser.Within_or_over_clause_keywordContext var1);

   void enterStandard_prediction_function_keyword(PlSqlParser.Standard_prediction_function_keywordContext var1);

   void exitStandard_prediction_function_keyword(PlSqlParser.Standard_prediction_function_keywordContext var1);

   void enterOver_clause(PlSqlParser.Over_clauseContext var1);

   void exitOver_clause(PlSqlParser.Over_clauseContext var1);

   void enterWindowing_clause(PlSqlParser.Windowing_clauseContext var1);

   void exitWindowing_clause(PlSqlParser.Windowing_clauseContext var1);

   void enterWindowing_type(PlSqlParser.Windowing_typeContext var1);

   void exitWindowing_type(PlSqlParser.Windowing_typeContext var1);

   void enterWindowing_elements(PlSqlParser.Windowing_elementsContext var1);

   void exitWindowing_elements(PlSqlParser.Windowing_elementsContext var1);

   void enterUsing_clause(PlSqlParser.Using_clauseContext var1);

   void exitUsing_clause(PlSqlParser.Using_clauseContext var1);

   void enterUsing_element(PlSqlParser.Using_elementContext var1);

   void exitUsing_element(PlSqlParser.Using_elementContext var1);

   void enterCollect_order_by_part(PlSqlParser.Collect_order_by_partContext var1);

   void exitCollect_order_by_part(PlSqlParser.Collect_order_by_partContext var1);

   void enterWithin_or_over_part(PlSqlParser.Within_or_over_partContext var1);

   void exitWithin_or_over_part(PlSqlParser.Within_or_over_partContext var1);

   void enterCost_matrix_clause(PlSqlParser.Cost_matrix_clauseContext var1);

   void exitCost_matrix_clause(PlSqlParser.Cost_matrix_clauseContext var1);

   void enterXml_passing_clause(PlSqlParser.Xml_passing_clauseContext var1);

   void exitXml_passing_clause(PlSqlParser.Xml_passing_clauseContext var1);

   void enterXml_attributes_clause(PlSqlParser.Xml_attributes_clauseContext var1);

   void exitXml_attributes_clause(PlSqlParser.Xml_attributes_clauseContext var1);

   void enterXml_namespaces_clause(PlSqlParser.Xml_namespaces_clauseContext var1);

   void exitXml_namespaces_clause(PlSqlParser.Xml_namespaces_clauseContext var1);

   void enterXml_table_column(PlSqlParser.Xml_table_columnContext var1);

   void exitXml_table_column(PlSqlParser.Xml_table_columnContext var1);

   void enterXml_general_default_part(PlSqlParser.Xml_general_default_partContext var1);

   void exitXml_general_default_part(PlSqlParser.Xml_general_default_partContext var1);

   void enterXml_multiuse_expression_element(PlSqlParser.Xml_multiuse_expression_elementContext var1);

   void exitXml_multiuse_expression_element(PlSqlParser.Xml_multiuse_expression_elementContext var1);

   void enterXmlroot_param_version_part(PlSqlParser.Xmlroot_param_version_partContext var1);

   void exitXmlroot_param_version_part(PlSqlParser.Xmlroot_param_version_partContext var1);

   void enterXmlroot_param_standalone_part(PlSqlParser.Xmlroot_param_standalone_partContext var1);

   void exitXmlroot_param_standalone_part(PlSqlParser.Xmlroot_param_standalone_partContext var1);

   void enterXmlserialize_param_enconding_part(PlSqlParser.Xmlserialize_param_enconding_partContext var1);

   void exitXmlserialize_param_enconding_part(PlSqlParser.Xmlserialize_param_enconding_partContext var1);

   void enterXmlserialize_param_version_part(PlSqlParser.Xmlserialize_param_version_partContext var1);

   void exitXmlserialize_param_version_part(PlSqlParser.Xmlserialize_param_version_partContext var1);

   void enterXmlserialize_param_ident_part(PlSqlParser.Xmlserialize_param_ident_partContext var1);

   void exitXmlserialize_param_ident_part(PlSqlParser.Xmlserialize_param_ident_partContext var1);

   void enterSql_plus_command(PlSqlParser.Sql_plus_commandContext var1);

   void exitSql_plus_command(PlSqlParser.Sql_plus_commandContext var1);

   void enterWhenever_command(PlSqlParser.Whenever_commandContext var1);

   void exitWhenever_command(PlSqlParser.Whenever_commandContext var1);

   void enterSet_command(PlSqlParser.Set_commandContext var1);

   void exitSet_command(PlSqlParser.Set_commandContext var1);

   void enterPartition_extension_clause(PlSqlParser.Partition_extension_clauseContext var1);

   void exitPartition_extension_clause(PlSqlParser.Partition_extension_clauseContext var1);

   void enterColumn_alias(PlSqlParser.Column_aliasContext var1);

   void exitColumn_alias(PlSqlParser.Column_aliasContext var1);

   void enterTable_alias(PlSqlParser.Table_aliasContext var1);

   void exitTable_alias(PlSqlParser.Table_aliasContext var1);

   void enterWhere_clause(PlSqlParser.Where_clauseContext var1);

   void exitWhere_clause(PlSqlParser.Where_clauseContext var1);

   void enterInto_clause(PlSqlParser.Into_clauseContext var1);

   void exitInto_clause(PlSqlParser.Into_clauseContext var1);

   void enterXml_column_name(PlSqlParser.Xml_column_nameContext var1);

   void exitXml_column_name(PlSqlParser.Xml_column_nameContext var1);

   void enterCost_class_name(PlSqlParser.Cost_class_nameContext var1);

   void exitCost_class_name(PlSqlParser.Cost_class_nameContext var1);

   void enterAttribute_name(PlSqlParser.Attribute_nameContext var1);

   void exitAttribute_name(PlSqlParser.Attribute_nameContext var1);

   void enterSavepoint_name(PlSqlParser.Savepoint_nameContext var1);

   void exitSavepoint_name(PlSqlParser.Savepoint_nameContext var1);

   void enterRollback_segment_name(PlSqlParser.Rollback_segment_nameContext var1);

   void exitRollback_segment_name(PlSqlParser.Rollback_segment_nameContext var1);

   void enterTable_var_name(PlSqlParser.Table_var_nameContext var1);

   void exitTable_var_name(PlSqlParser.Table_var_nameContext var1);

   void enterSchema_name(PlSqlParser.Schema_nameContext var1);

   void exitSchema_name(PlSqlParser.Schema_nameContext var1);

   void enterRoutine_name(PlSqlParser.Routine_nameContext var1);

   void exitRoutine_name(PlSqlParser.Routine_nameContext var1);

   void enterPackage_name(PlSqlParser.Package_nameContext var1);

   void exitPackage_name(PlSqlParser.Package_nameContext var1);

   void enterImplementation_type_name(PlSqlParser.Implementation_type_nameContext var1);

   void exitImplementation_type_name(PlSqlParser.Implementation_type_nameContext var1);

   void enterParameter_name(PlSqlParser.Parameter_nameContext var1);

   void exitParameter_name(PlSqlParser.Parameter_nameContext var1);

   void enterReference_model_name(PlSqlParser.Reference_model_nameContext var1);

   void exitReference_model_name(PlSqlParser.Reference_model_nameContext var1);

   void enterMain_model_name(PlSqlParser.Main_model_nameContext var1);

   void exitMain_model_name(PlSqlParser.Main_model_nameContext var1);

   void enterContainer_tableview_name(PlSqlParser.Container_tableview_nameContext var1);

   void exitContainer_tableview_name(PlSqlParser.Container_tableview_nameContext var1);

   void enterAggregate_function_name(PlSqlParser.Aggregate_function_nameContext var1);

   void exitAggregate_function_name(PlSqlParser.Aggregate_function_nameContext var1);

   void enterQuery_name(PlSqlParser.Query_nameContext var1);

   void exitQuery_name(PlSqlParser.Query_nameContext var1);

   void enterGrantee_name(PlSqlParser.Grantee_nameContext var1);

   void exitGrantee_name(PlSqlParser.Grantee_nameContext var1);

   void enterRole_name(PlSqlParser.Role_nameContext var1);

   void exitRole_name(PlSqlParser.Role_nameContext var1);

   void enterConstraint_name(PlSqlParser.Constraint_nameContext var1);

   void exitConstraint_name(PlSqlParser.Constraint_nameContext var1);

   void enterLabel_name(PlSqlParser.Label_nameContext var1);

   void exitLabel_name(PlSqlParser.Label_nameContext var1);

   void enterType_name(PlSqlParser.Type_nameContext var1);

   void exitType_name(PlSqlParser.Type_nameContext var1);

   void enterSequence_name(PlSqlParser.Sequence_nameContext var1);

   void exitSequence_name(PlSqlParser.Sequence_nameContext var1);

   void enterException_name(PlSqlParser.Exception_nameContext var1);

   void exitException_name(PlSqlParser.Exception_nameContext var1);

   void enterFunction_name(PlSqlParser.Function_nameContext var1);

   void exitFunction_name(PlSqlParser.Function_nameContext var1);

   void enterProcedure_name(PlSqlParser.Procedure_nameContext var1);

   void exitProcedure_name(PlSqlParser.Procedure_nameContext var1);

   void enterTrigger_name(PlSqlParser.Trigger_nameContext var1);

   void exitTrigger_name(PlSqlParser.Trigger_nameContext var1);

   void enterVariable_name(PlSqlParser.Variable_nameContext var1);

   void exitVariable_name(PlSqlParser.Variable_nameContext var1);

   void enterIndex_name(PlSqlParser.Index_nameContext var1);

   void exitIndex_name(PlSqlParser.Index_nameContext var1);

   void enterCursor_name(PlSqlParser.Cursor_nameContext var1);

   void exitCursor_name(PlSqlParser.Cursor_nameContext var1);

   void enterRecord_name(PlSqlParser.Record_nameContext var1);

   void exitRecord_name(PlSqlParser.Record_nameContext var1);

   void enterCollection_name(PlSqlParser.Collection_nameContext var1);

   void exitCollection_name(PlSqlParser.Collection_nameContext var1);

   void enterLink_name(PlSqlParser.Link_nameContext var1);

   void exitLink_name(PlSqlParser.Link_nameContext var1);

   void enterColumn_name(PlSqlParser.Column_nameContext var1);

   void exitColumn_name(PlSqlParser.Column_nameContext var1);

   void enterRecycle_bin_tableview_name(PlSqlParser.Recycle_bin_tableview_nameContext var1);

   void exitRecycle_bin_tableview_name(PlSqlParser.Recycle_bin_tableview_nameContext var1);

   void enterTableview_name(PlSqlParser.Tableview_nameContext var1);

   void exitTableview_name(PlSqlParser.Tableview_nameContext var1);

   void enterXmltable(PlSqlParser.XmltableContext var1);

   void exitXmltable(PlSqlParser.XmltableContext var1);

   void enterChar_set_name(PlSqlParser.Char_set_nameContext var1);

   void exitChar_set_name(PlSqlParser.Char_set_nameContext var1);

   void enterSynonym_name(PlSqlParser.Synonym_nameContext var1);

   void exitSynonym_name(PlSqlParser.Synonym_nameContext var1);

   void enterSchema_object_name(PlSqlParser.Schema_object_nameContext var1);

   void exitSchema_object_name(PlSqlParser.Schema_object_nameContext var1);

   void enterDir_object_name(PlSqlParser.Dir_object_nameContext var1);

   void exitDir_object_name(PlSqlParser.Dir_object_nameContext var1);

   void enterUser_object_name(PlSqlParser.User_object_nameContext var1);

   void exitUser_object_name(PlSqlParser.User_object_nameContext var1);

   void enterGrant_object_name(PlSqlParser.Grant_object_nameContext var1);

   void exitGrant_object_name(PlSqlParser.Grant_object_nameContext var1);

   void enterColumn_list(PlSqlParser.Column_listContext var1);

   void exitColumn_list(PlSqlParser.Column_listContext var1);

   void enterParen_column_list(PlSqlParser.Paren_column_listContext var1);

   void exitParen_column_list(PlSqlParser.Paren_column_listContext var1);

   void enterKeep_clause(PlSqlParser.Keep_clauseContext var1);

   void exitKeep_clause(PlSqlParser.Keep_clauseContext var1);

   void enterFunction_argument(PlSqlParser.Function_argumentContext var1);

   void exitFunction_argument(PlSqlParser.Function_argumentContext var1);

   void enterFunction_argument_analytic(PlSqlParser.Function_argument_analyticContext var1);

   void exitFunction_argument_analytic(PlSqlParser.Function_argument_analyticContext var1);

   void enterFunction_argument_modeling(PlSqlParser.Function_argument_modelingContext var1);

   void exitFunction_argument_modeling(PlSqlParser.Function_argument_modelingContext var1);

   void enterRespect_or_ignore_nulls(PlSqlParser.Respect_or_ignore_nullsContext var1);

   void exitRespect_or_ignore_nulls(PlSqlParser.Respect_or_ignore_nullsContext var1);

   void enterArgument(PlSqlParser.ArgumentContext var1);

   void exitArgument(PlSqlParser.ArgumentContext var1);

   void enterType_spec(PlSqlParser.Type_specContext var1);

   void exitType_spec(PlSqlParser.Type_specContext var1);

   void enterDatatype(PlSqlParser.DatatypeContext var1);

   void exitDatatype(PlSqlParser.DatatypeContext var1);

   void enterPrecision_part(PlSqlParser.Precision_partContext var1);

   void exitPrecision_part(PlSqlParser.Precision_partContext var1);

   void enterCharacter_varying(PlSqlParser.Character_varyingContext var1);

   void exitCharacter_varying(PlSqlParser.Character_varyingContext var1);

   void enterChar_varying(PlSqlParser.Char_varyingContext var1);

   void exitChar_varying(PlSqlParser.Char_varyingContext var1);

   void enterNchar_varying(PlSqlParser.Nchar_varyingContext var1);

   void exitNchar_varying(PlSqlParser.Nchar_varyingContext var1);

   void enterNational_character_varying(PlSqlParser.National_character_varyingContext var1);

   void exitNational_character_varying(PlSqlParser.National_character_varyingContext var1);

   void enterNational_character(PlSqlParser.National_characterContext var1);

   void exitNational_character(PlSqlParser.National_characterContext var1);

   void enterNational_char_varying(PlSqlParser.National_char_varyingContext var1);

   void exitNational_char_varying(PlSqlParser.National_char_varyingContext var1);

   void enterNational_char(PlSqlParser.National_charContext var1);

   void exitNational_char(PlSqlParser.National_charContext var1);

   void enterNative_datatype_element(PlSqlParser.Native_datatype_elementContext var1);

   void exitNative_datatype_element(PlSqlParser.Native_datatype_elementContext var1);

   void enterBind_variable(PlSqlParser.Bind_variableContext var1);

   void exitBind_variable(PlSqlParser.Bind_variableContext var1);

   void enterGeneral_element(PlSqlParser.General_elementContext var1);

   void exitGeneral_element(PlSqlParser.General_elementContext var1);

   void enterGeneral_element_part(PlSqlParser.General_element_partContext var1);

   void exitGeneral_element_part(PlSqlParser.General_element_partContext var1);

   void enterTable_element(PlSqlParser.Table_elementContext var1);

   void exitTable_element(PlSqlParser.Table_elementContext var1);

   void enterObject_privilege(PlSqlParser.Object_privilegeContext var1);

   void exitObject_privilege(PlSqlParser.Object_privilegeContext var1);

   void enterSystem_privilege(PlSqlParser.System_privilegeContext var1);

   void exitSystem_privilege(PlSqlParser.System_privilegeContext var1);

   void enterConstant(PlSqlParser.ConstantContext var1);

   void exitConstant(PlSqlParser.ConstantContext var1);

   void enterNumeric(PlSqlParser.NumericContext var1);

   void exitNumeric(PlSqlParser.NumericContext var1);

   void enterNumeric_negative(PlSqlParser.Numeric_negativeContext var1);

   void exitNumeric_negative(PlSqlParser.Numeric_negativeContext var1);

   void enterQuoted_string(PlSqlParser.Quoted_stringContext var1);

   void exitQuoted_string(PlSqlParser.Quoted_stringContext var1);

   void enterIdentifier(PlSqlParser.IdentifierContext var1);

   void exitIdentifier(PlSqlParser.IdentifierContext var1);

   void enterId_expression(PlSqlParser.Id_expressionContext var1);

   void exitId_expression(PlSqlParser.Id_expressionContext var1);

   void enterOuter_join_sign(PlSqlParser.Outer_join_signContext var1);

   void exitOuter_join_sign(PlSqlParser.Outer_join_signContext var1);

   void enterRegular_id(PlSqlParser.Regular_idContext var1);

   void exitRegular_id(PlSqlParser.Regular_idContext var1);

   void enterNon_reserved_keywords_in_12c(PlSqlParser.Non_reserved_keywords_in_12cContext var1);

   void exitNon_reserved_keywords_in_12c(PlSqlParser.Non_reserved_keywords_in_12cContext var1);

   void enterNon_reserved_keywords_pre12c(PlSqlParser.Non_reserved_keywords_pre12cContext var1);

   void exitNon_reserved_keywords_pre12c(PlSqlParser.Non_reserved_keywords_pre12cContext var1);

   void enterString_function_name(PlSqlParser.String_function_nameContext var1);

   void exitString_function_name(PlSqlParser.String_function_nameContext var1);

   void enterNumeric_function_name(PlSqlParser.Numeric_function_nameContext var1);

   void exitNumeric_function_name(PlSqlParser.Numeric_function_nameContext var1);
}
