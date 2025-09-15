package com.seeyon.apps.kkSupplier.manager.impl;



import com.seeyon.apps.kkSupplier.manager.KkSupplierManager;
import com.seeyon.ctp.common.AppContext;
import com.seeyon.ctp.common.ctpenum.dao.cache.CtpEnumItemCache;
import com.seeyon.ctp.common.ctpenumnew.manager.EnumManager;
import com.seeyon.ctp.common.po.ctpenumnew.CtpEnumItem;
import com.seeyon.ctp.organization.bo.V3xOrgDepartment;
import com.seeyon.ctp.organization.bo.V3xOrgMember;
import com.seeyon.ctp.organization.manager.OrgManager;
import com.seeyon.ctp.util.annotation.Inject;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

public class KkSupplierManagerImpl implements KkSupplierManager {

    private static final Log log = LogFactory.getLog(KkSupplierManagerImpl.class);
    private OrgManager orgManager;
    public OrgManager getOrgManager() {
        return this.orgManager;
    }
    public void setOrgManager(OrgManager orgManager){
        this.orgManager = orgManager;
    }

    @Inject
    private CtpEnumItemCache ctpEnumItemCache;
    /**
     * @param enumItemId 枚举id
     * @return 枚举编码
     */
    public String getEnumCode(String enumItemId) {
        if (enumItemId == null || enumItemId.equals("")) {
            return "";
        }
        log.info("#kklogs.kkKingdee======getEnumCode enumItemId" + enumItemId);
        EnumManager enumManager = (EnumManager) AppContext.getBean("enumManagerNew");
        CtpEnumItem item = enumManager.getEnumItem(Long.valueOf(enumItemId));
        log.info("#kklogs.kkKingdee======getEnumCode" + item);
        if (null != item) {
            return item.getEnumItemCode();
        }
        return null;
    }
    /**
     * 获得下拉选项对应的值
     *
     * @param enumId
     * @return
     */
    public String getEnumValue(String enumId) {
        if (enumId == null || enumId.equals("")) {
            return "";
        }
        log.info("#kklogs.kkKingdee======getEnumCode enumId" + enumId);
        EnumManager enumManager = (EnumManager) AppContext.getBean("enumManagerNew");
        CtpEnumItem ctpEnumItem = enumManager.getEnumItem(Long.valueOf(enumId));
        log.info("#kklogs.kkKingdee======getEnumCode ctpEnumItem" + ctpEnumItem);
        return ctpEnumItem.getShowvalue();
    }

    /**
     * 获取部门显示名
     * @param departmentId 部门ID
     * @return
     */
    public String getDepartmentName(Long departmentId) {
        try {
            //部门
            V3xOrgDepartment departmentInfo= orgManager.getDepartmentById(departmentId);
            String departmentName = departmentInfo.getName();
            return departmentName;
        }catch (Exception e)
        {
            log.error("=========获取部门编码失败:"+e);
        }
        return "";
    }

    /**
     * 获取人员的显示名
     * @param personnelId 人员ID
     * @return
     */
    public String getPersonnelName(Long personnelId) {
        try {
            //人员
            V3xOrgMember PersonnelInfo = orgManager.getMemberById(personnelId);
            return PersonnelInfo.getName();
        }catch (Exception e)
        {
            log.error("=========获取人员编码失败:"+e);
        }
        return "";
    }
    /**
     * 获取部门编码
     * @param departmentId 部门ID
     * @return
     */
    public String getDepartmentCode(Long departmentId) {
        try {
            //部门
            V3xOrgDepartment departmentInfo= orgManager.getDepartmentById(departmentId);
            String departmentName = departmentInfo.getCode();
            return departmentName;
        }catch (Exception e)
        {
            log.error("=========获取部门编码失败:"+e);
        }
        return "";
    }

    /**
     * c
     * @param personnelId 人员ID
     * @return
     */
    public String getPersonnelCode(Long personnelId) {
        try {
            //人员
            log.info("#kklogs.kkKingdee获取人员的编码=====getPersonnelCode personnelId++++++++" + personnelId);
            V3xOrgMember PersonnelInfo = orgManager.getMemberById(personnelId);
            log.info("#kklogs.kkKingdee获取人员的编码=====getPersonnelCode PersonnelInfo-------" + PersonnelInfo);
            return PersonnelInfo.getCode();

        }catch (Exception e)
        {
            log.error("=========获取人员编码失败:"+e);
        }
        return "";
    }

    /**
     * 获取枚举值
     * @param enumItemId 枚举id
     * @return 枚举编码
     */
    public String getEnumCodeValue(String enumItemId) {
        if (enumItemId == null || enumItemId.equals("")) {
            return "";
        }
        log.info("#kklogs.kkKingdee======getEnumCode enumItemId" + enumItemId);
        EnumManager enumManager = (EnumManager) AppContext.getBean("enumManagerNew");
        CtpEnumItem item = enumManager.getEnumItem(Long.valueOf(enumItemId));
        log.info("#kklogs.kkKingdee======getEnumCode" + item);
        if (null != item) {
            return item.getEnumvalue();
        }
        return null;
    }
}
