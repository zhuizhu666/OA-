package com.seeyon.apps.kkSupplier.manager;

public interface KkSupplierManager {

    String getEnumCode(String enumItemId);
    String getEnumValue(String enumId);
    String getDepartmentName(Long departmentId);
    String getPersonnelName(Long personnelId);

    String getDepartmentCode(Long departmentId);
    String getPersonnelCode(Long personnelId);

    String getEnumCodeValue(String enumItemId);

}
