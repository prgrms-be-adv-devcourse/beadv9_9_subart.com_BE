package com.subart.content.novel.application;

import com.subart.content.novel.application.view.NovelUnitSaleView;
import com.subart.content.novel.domain.NovelUnitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

// 회차 조회.
@Service
@RequiredArgsConstructor
public class NovelUnitQueryService {

    private final NovelUnitRepository novelUnitRepository;
    private final NovelRentalProperties novelRentalProperties;

    // 여러 회차의 판매 정보를 한 번에 돌려준다. 없는 회차는 빼고, 팔지 않는 회차는 onSale을 false로 답한다.
    @Transactional(readOnly = true)
    public List<NovelUnitSaleView> findSales(Collection<Long> unitIds) {
        return novelUnitRepository.findAllWithSeason(unitIds).stream()
            .map(found -> NovelUnitSaleView.from(found, novelRentalProperties.rentalDuration()))
            .toList();
    }
}
