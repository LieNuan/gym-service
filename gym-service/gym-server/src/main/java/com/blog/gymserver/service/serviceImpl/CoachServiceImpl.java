package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.constant.RedisKeyConstant;
import com.blog.enums.CoachStatusEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.CoachMapper;
import com.blog.gymserver.service.AppCacheService;
import com.blog.gymserver.service.CoachService;
import com.blog.pojo.dto.CoachCreateDTO;
import com.blog.pojo.dto.CoachQueryDTO;
import com.blog.pojo.dto.CoachUpdateDTO;
import com.blog.pojo.entity.Coach;
import com.blog.pojo.vo.AppCoachVO;
import com.blog.pojo.vo.CoachVO;
import com.blog.result.PageResult;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class CoachServiceImpl implements CoachService {

    private final CoachMapper coachMapper;

    private final AppCacheService appCacheService;

    @Override
    public PageResult<CoachVO> pageQuery(CoachQueryDTO coachQueryDTO) {
        long pageNum = coachQueryDTO.getPage() == null || coachQueryDTO.getPage() < 1 ? 1 : coachQueryDTO.getPage();
        long pageSize = coachQueryDTO.getPageSize() == null || coachQueryDTO.getPageSize() < 1 ? 10 : coachQueryDTO.getPageSize();
        if (pageSize > 100) {
            pageSize = 100;
        }
        LambdaQueryWrapper<Coach> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(coachQueryDTO.getKeyword())) {
            String keyWord = coachQueryDTO.getKeyword();
            wrapper.and(w -> w.like(Coach::getName, keyWord)
                    .or().like(Coach::getMobile, keyWord)
                    .or().like(Coach::getSpecialty, keyWord));
        }
        wrapper.eq(coachQueryDTO.getStatus() != null, Coach::getStatus, coachQueryDTO.getStatus())
                .orderByAsc(Coach::getSort)
                .orderByDesc(Coach::getId);

        Page<Coach> page = coachMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<CoachVO> voList = page.getRecords()
                .stream()
                .map(this::toVO)
                .toList();
        return PageResult.of(voList,page.getTotal(),page.getCurrent(),page.getSize());
    }

    @Override
    public CoachVO save(CoachCreateDTO coachCreateDTO) {
        Coach coach = new Coach();
        //判断手机号非空
        String mobile = StringUtils.hasText(coachCreateDTO.getMobile())?coachCreateDTO.getMobile().trim():null;
        //判断手机号是否重复
        if(mobile!=null){
            Long count = coachMapper.selectCount(new LambdaQueryWrapper<Coach>()
                    .eq(Coach::getMobile,mobile));
            if(count>0){
                throw new BusinessException("该手机号已存在教练");
            }
        }
        BeanUtils.copyProperties(coachCreateDTO,coach);
        coach.setMobile(mobile);
        //因为是Not Null,不能为空
        coach.setGender(coach.getGender() == null ? 0 : coach.getGender());
        coach.setTeachYears(coach.getTeachYears() == null ? 0 : coach.getTeachYears());
        coach.setSort(coach.getSort() == null ? 0 : coach.getSort());
        coach.setStatus(CoachStatusEnum.ON_JOB.getCode());
        coachMapper.insert(coach);
        evictAppCache();
        // 自增 id 会被回填，但 createdAt/updatedAt 是数据库默认值，实体里还是 null，需要回查一次,
        // nb
        return toVO(coachMapper.selectById(coach.getId()));
    }

    @Override
    public CoachVO delete(Long id){
        // 只查一次，后面复用这个对象，避免同一请求反复查库和中间状态变化导致的 NPE
        Coach coach = coachMapper.selectById(id);
        if(coach==null){
            throw new BusinessException("教练不存在");
        }
        if(CoachStatusEnum.RESIGNED.getCode().equals(coach.getStatus())) {
            throw new BusinessException("教练已离职");
        }
        // 离职是状态变更，不做物理删除，排期和预约还在引用这个 id
        coach.setStatus(CoachStatusEnum.RESIGNED.getCode());
        coachMapper.updateById(coach);
        evictAppCache();
        return toVO(coach);
    }

    @Override
    public CoachVO update(Long id,CoachUpdateDTO coachUpdateDTO) {
        Coach coach = coachMapper.selectById(id);
        if(coach==null){
            throw new BusinessException("教练不存在");
        }
        String mobile = StringUtils.hasText(coachUpdateDTO.getMobile()) ? coachUpdateDTO.getMobile().trim() : null;
        // 手机号发生变更时才查重，排除自己
        if (mobile != null && !mobile.equals(coach.getMobile())) {
            Long count = coachMapper.selectCount(new LambdaQueryWrapper<Coach>()
                    .eq(Coach::getMobile, mobile)
                    .ne(Coach::getId, id));
            if (count > 0) {
                throw new BusinessException("该手机号已存在教练");
            }
        }
        BeanUtils.copyProperties(coachUpdateDTO,coach);
        coach.setMobile(mobile);
        coachMapper.updateById(coach);
        evictAppCache();
        return toVO(coach);
    }

    @Override
    public List<AppCoachVO> listAppCoaches() {
        // 教练页免登录，缓存全局共享，30 分钟自动过期
        String key = RedisKeyConstant.appCacheKey("coach:list", "all");
        List<AppCoachVO> cached = appCacheService.get(key, new TypeReference<List<AppCoachVO>>() {});
        if (cached != null) {
            return cached;
        }
        // 只查在职教练，排序与管理端一致：sort 升序 + id 降序兜底，避免翻页重复漏数据
        List<Coach> coaches = coachMapper.selectList(new LambdaQueryWrapper<Coach>()
                .eq(Coach::getStatus, CoachStatusEnum.ON_JOB.getCode())
                .orderByAsc(Coach::getSort)
                .orderByDesc(Coach::getId));
        List<AppCoachVO> list = coaches.stream()
                .map(this::toAppVO)
                .toList();
        appCacheService.put(key, list);
        return list;
    }

    /**
     * 教练数据变更后清理小程序端缓存：教练列表缓存，以及冗余了教练姓名的排期缓存
     */
    private void evictAppCache() {
        appCacheService.deleteByPrefix(RedisKeyConstant.appCacheKeyPrefix("coach:list"));
        appCacheService.deleteByPrefix(RedisKeyConstant.appCacheKeyPrefix("course:list"));
    }

    //小程序端精简展示对象：手机号、备注等管理字段不暴露
    private AppCoachVO toAppVO(Coach coach) {
        AppCoachVO vo = new AppCoachVO();
        BeanUtils.copyProperties(coach, vo);
        return vo;
    }

    private CoachVO toVO(Coach coach){
            CoachVO vo = new CoachVO();
            BeanUtils.copyProperties(coach,vo);
            vo.setStatusName(CoachStatusEnum.descOf(coach.getStatus()));
            return vo;
    }
}
