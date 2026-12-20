<?php

namespace App\Controllers\Api;

use App\Models\ReceivableModel;
use App\Models\ReceivablePaymentModel;

/**
 * Piutang: catatan utang pelanggan.
 * Status dihitung otomatis: "unpaid" (masih ada sisa) atau "paid" (lunas).
 */
class ReceivableController extends BaseApi
{
    /** SELECT dasar: piutang + total yang sudah dibayar. */
    private function baseQuery(int $uid)
    {
        return db_connect()->table('receivables r')
            ->select('r.*, COALESCE((SELECT SUM(p.amount) FROM receivable_payments p WHERE p.receivable_id = r.id), 0) AS paid_amount', false)
            ->where('r.user_id', $uid);
    }

    private function formatRow(array $r): array
    {
        $amount    = (float) $r['amount'];
        $paid      = (float) $r['paid_amount'];
        $remaining = max($amount - $paid, 0);

        $r['amount']      = $amount;
        $r['paid_amount'] = $paid;
        $r['remaining']   = $remaining;
        $r['status']      = $remaining <= 0 ? 'paid' : 'unpaid';
        $r['overdue']     = $remaining > 0 && ! empty($r['due_date']) && $r['due_date'] < date('Y-m-d');

        return $r;
    }

    /** GET api/receivables?status=unpaid|paid */
    public function index()
    {
        $uid    = $this->userId();
        $status = $this->request->getGet('status');

        $rows = $this->baseQuery($uid)
            ->orderBy('r.trx_date', 'DESC')->orderBy('r.id', 'DESC')
            ->get()->getResultArray();

        $items = array_map([$this, 'formatRow'], $rows);

        // Ringkasan dihitung dari semua data (sebelum difilter)
        $total = 0.0;
        $paid  = 0.0;
        $count = 0;
        foreach ($items as $it) {
            $total += $it['amount'];
            $paid  += $it['paid_amount'];
            if ($it['status'] === 'unpaid') {
                $count++;
            }
        }

        if (in_array($status, ['paid', 'unpaid'], true)) {
            $items = array_values(array_filter($items, static fn ($i) => $i['status'] === $status));
        }

        return $this->ok([
            'summary' => [
                'total'        => $total,
                'paid'         => $paid,
                'remaining'    => max($total - $paid, 0),
                'unpaid_count' => $count,
            ],
            'items' => $items,
        ]);
    }

    /** GET api/receivables/(:num) -> detail + riwayat pembayaran */
    public function show($id = null)
    {
        $uid = $this->userId();
        $row = $this->baseQuery($uid)->where('r.id', (int) $id)->get()->getRowArray();

        if (! $row) {
            return $this->bad('Piutang tidak ditemukan', 404);
        }

        $data             = $this->formatRow($row);
        $data['payments'] = (new ReceivablePaymentModel())
            ->where('receivable_id', (int) $id)->where('user_id', $uid)
            ->orderBy('paid_date', 'DESC')->orderBy('id', 'DESC')->findAll();

        return $this->ok($data);
    }

    /** POST api/receivables */
    public function create()
    {
        $data = $this->input();

        $rules = [
            'customer_name' => 'required|max_length[150]',
            'phone'         => 'permit_empty|max_length[30]',
            'amount'        => 'required|numeric|greater_than[0]',
            'trx_date'      => 'required|valid_date[Y-m-d]',
            'due_date'      => 'permit_empty|valid_date[Y-m-d]',
            'note'          => 'permit_empty|max_length[500]',
        ];

        if (! $this->validateData($data, $rules)) {
            return $this->bad(
                array_values($this->validator->getErrors())[0] ?? 'Data tidak valid',
                422,
                $this->validator->getErrors()
            );
        }

        $model = new ReceivableModel();
        $id    = $model->insert([
            'user_id'       => $this->userId(),
            'customer_name' => trim($data['customer_name']),
            'phone'         => ($data['phone'] ?? '') !== '' ? $data['phone'] : null,
            'amount'        => $data['amount'],
            'trx_date'      => $data['trx_date'],
            'due_date'      => ($data['due_date'] ?? '') !== '' ? $data['due_date'] : null,
            'note'          => ($data['note'] ?? '') !== '' ? $data['note'] : null,
        ]);

        $row = $this->baseQuery($this->userId())->where('r.id', $id)->get()->getRowArray();

        return $this->ok($this->formatRow($row), 'Piutang disimpan', 201);
    }

    /** POST api/receivables/(:num)/pay -> catat pembayaran / cicilan */
    public function pay($id = null)
    {
        $uid = $this->userId();
        $row = $this->baseQuery($uid)->where('r.id', (int) $id)->get()->getRowArray();

        if (! $row) {
            return $this->bad('Piutang tidak ditemukan', 404);
        }
        $row = $this->formatRow($row);

        $data  = $this->input();
        $rules = [
            'amount'    => 'required|numeric|greater_than[0]',
            'paid_date' => 'required|valid_date[Y-m-d]',
            'note'      => 'permit_empty|max_length[500]',
        ];

        if (! $this->validateData($data, $rules)) {
            return $this->bad(
                array_values($this->validator->getErrors())[0] ?? 'Data tidak valid',
                422,
                $this->validator->getErrors()
            );
        }

        if ($row['remaining'] <= 0) {
            return $this->bad('Piutang ini sudah lunas', 422);
        }
        if ((float) $data['amount'] > $row['remaining']) {
            return $this->bad('Nominal melebihi sisa piutang', 422);
        }

        (new ReceivablePaymentModel())->insert([
            'receivable_id' => (int) $id,
            'user_id'       => $uid,
            'amount'        => $data['amount'],
            'paid_date'     => $data['paid_date'],
            'note'          => ($data['note'] ?? '') !== '' ? $data['note'] : null,
        ]);

        $fresh = $this->baseQuery($uid)->where('r.id', (int) $id)->get()->getRowArray();

        return $this->ok($this->formatRow($fresh), 'Pembayaran dicatat', 201);
    }

    /** DELETE api/receivables/(:num) (riwayat pembayarannya ikut terhapus) */
    public function delete($id = null)
    {
        $model = new ReceivableModel();
        $row   = $model->where('user_id', $this->userId())->find($id);

        if (! $row) {
            return $this->bad('Piutang tidak ditemukan', 404);
        }
        $model->delete($id);

        return $this->ok(null, 'Piutang dihapus');
    }
}