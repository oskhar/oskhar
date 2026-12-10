```

SELECT p.payment_master_id,
       d.payment_detail_id,
       d.bill_org_id AS biller_code
FROM t_local_payment p
JOIN t_detail_local_payment d
  ON d.payment_master_id = p.payment_master_id
WHERE p.product_code = 'BP'
  AND EXISTS (
      SELECT 1
      FROM t_bill_merchant m
      WHERE m.merchant_no = d.bill_org_id
        AND (
            LOWER(TRIM(m.category_id)) = 'virtual account'
            OR LOWER(TRIM(m.category_en)) = 'virtual account'
        )
  );
```
