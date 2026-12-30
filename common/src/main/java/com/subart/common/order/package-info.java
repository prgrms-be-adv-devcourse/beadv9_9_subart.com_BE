/**
 * 주문과, 주문이 부르는 서비스가 함께 지키는 한도.
 *
 * <p>여러 서비스의 값이 다르면 주문이 실패하는 것만 둔다.
 * Spring과 JPA에 묶이지 않는 순수 Java다.
 *
 * <p>한 서비스만 쓰는 한도는 여기 두지 않는다. 그 서비스의 domain 계층이 정한다.
 */
package com.subart.common.order;
