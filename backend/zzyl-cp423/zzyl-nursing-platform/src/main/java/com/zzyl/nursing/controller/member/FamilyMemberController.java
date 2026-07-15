package com.zzyl.nursing.controller.member;

import com.zzyl.common.core.controller.BaseController;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.nursing.dto.BindElderRequest;
import com.zzyl.nursing.dto.UserLoginRequestDto;
import com.zzyl.nursing.service.IDeviceService;
import com.zzyl.nursing.service.IFamilyMemberService;
import com.zzyl.nursing.vo.FamilyElderVo;
import com.zzyl.nursing.vo.LoginVo;
import com.zzyl.framework.web.service.TokenService;
import io.jsonwebtoken.Claims;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 老人家属Controller
 *
 * @author ruoyi
 * @date 2024-09-02
 */
@RestController
@RequestMapping("/member/user")
@Api(tags = "老人家属相关接口")
public class FamilyMemberController extends BaseController {

    @Autowired
    private IFamilyMemberService familyMemberService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private IDeviceService deviceService;

    /**
     * 从请求token中解析当前家属用户ID
     */
    private Long getFamilyMemberId(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token == null || token.isEmpty()) {
            return null;
        }
        Claims claims = tokenService.parseToken(token);
        return claims.get("userId", Long.class);
    }

    @PostMapping("/login")
    @ApiOperation("小程序登录")
    public AjaxResult login(@RequestBody UserLoginRequestDto userLoginRequestDto) {
        LoginVo loginVo = familyMemberService.login(userLoginRequestDto);
        return success(loginVo);
    }

    @PostMapping("/add")
    @ApiOperation("绑定家人")
    public AjaxResult add(@RequestBody BindElderRequest request, HttpServletRequest httpRequest) {
        try {
            Long familyMemberId = getFamilyMemberId(httpRequest);
            if (familyMemberId == null) {
                return error("请先登录");
            }
            if (request.getName() == null || request.getName().trim().isEmpty()) {
                return error("请填写家人姓名");
            }
            if (request.getIdCard() == null || request.getIdCard().trim().isEmpty()) {
                return error("请填写身份证号");
            }
            familyMemberService.bindElder(familyMemberId, request);
            return success();
        } catch (RuntimeException e) {
            return error(e.getMessage());
        }
    }

    @GetMapping("/list-by-page")
    @ApiOperation("分页查询已绑定家人列表")
    public AjaxResult listByPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest httpRequest) {
        try {
            Long familyMemberId = getFamilyMemberId(httpRequest);
            if (familyMemberId == null) {
                return error("请先登录");
            }

            List<FamilyElderVo> allList = familyMemberService.getElderList(familyMemberId);

            // 手动分页
            int total = allList.size();
            int fromIndex = (pageNum - 1) * pageSize;
            if (fromIndex >= total) {
                fromIndex = 0;
            }
            int toIndex = Math.min(fromIndex + pageSize, total);
            List<FamilyElderVo> pageList = allList.subList(fromIndex, toIndex);

            // 直接构建 AjaxResult，不加 success() 包裹，避免双层嵌套
            AjaxResult result = new AjaxResult();
            result.put("code", 200);
            result.put("msg", "操作成功");
            result.put("data", pageList);
            result.put("pages", (int) Math.ceil((double) total / pageSize));
            return result;
        } catch (RuntimeException e) {
            return error(e.getMessage());
        }
    }

    @GetMapping("/my")
    @ApiOperation("查询所有已绑定家人")
    public AjaxResult my(HttpServletRequest httpRequest) {
        try {
            Long familyMemberId = getFamilyMemberId(httpRequest);
            if (familyMemberId == null) {
                return error("请先登录");
            }
            List<FamilyElderVo> list = familyMemberService.getElderList(familyMemberId);
            return success(list);
        } catch (RuntimeException e) {
            return error(e.getMessage());
        }
    }

    @DeleteMapping("/deleteById")
    @ApiOperation("解绑家人")
    public AjaxResult deleteById(@RequestParam Long id, HttpServletRequest httpRequest) {
        try {
            Long familyMemberId = getFamilyMemberId(httpRequest);
            if (familyMemberId == null) {
                return error("请先登录");
            }
            familyMemberService.unbindElder(familyMemberId, id);
            return success();
        } catch (RuntimeException e) {
            return error(e.getMessage());
        }
    }

    @GetMapping("/queryServiceProperties/{iotId}")
    @ApiOperation("查询健康数据（小程序端）")
    public AjaxResult queryServiceProperties(@ApiParam(value = "物联网设备ID", required = true) @PathVariable("iotId") String iotId) {
        return deviceService.queryServiceProperties(iotId);
    }
}
