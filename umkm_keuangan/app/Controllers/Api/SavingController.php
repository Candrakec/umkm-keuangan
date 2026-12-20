<?php

namespace App\Controllers\Api;

use App\Models\SavingModel;

/** Tabungan: setor (deposit) dan tarik (withdraw). Saldo = total setor - total tarik. */
class SavingController extends BaseApi
{
    private function totals(int $uid): array
    {
        $row = db_connect()->table('savings')
            ->select("COALESCE(SUM(CASE WHEN type='deposit' THEN amount END),0) AS dep, COALESCE(SUM(CASE WHEN type='withdraw' THEN amount END),0) AS wd", false)
            ->where('user_id', $uid)->get()->getRow();

        $dep = (float) $row->dep;
        $wd  = (float) $row->wd;

        return [
            'balance'        => $dep - $wd,
            'total_deposit'  => $dep,
            'total_withdraw' => $wd,
        ];
    }

    /** GET api/savings */
    public function index()
    {
        $uid  = $this->userId();
        $rows = (new SavingModel())->where('user_id', $uid)
            ->orderBy('sv_date', 'DESC')->orderBy('id', 'DESC')->findAll();

        foreach ($rows as &$r) {
            $r['amount'] = (float) $r['amount'];
        }
        unset($r);

        return $this->ok($this->totals($uid) + ['items' => $rows]);
    }

    /** POST api/savings */
    public function create()
    {
        $uid  = $this->userId();
        $data = $this->input();

        $rules = [
            'type'    => 'required|in_list[deposit,withdraw]',
            'title'   => 'required|max_length[150]',
            'amount'  => 'required|numeric|greater_than[0]',
            'sv_date' => 'required|valid_date[Y-m-d]',
            'note'    => 'permit_empty|max_length[500]',
        ];

        if (! $this->validateData($data, $rules)) {
            return $this->bad(
                array_values($this->validator->getErrors())[0] ?? 'Data tidak valid',
                422,
                $this->validator->getErrors()
            );
        }

        if ($data['type'] === 'withdraw' && (float) $data['amount'] > $this->totals($uid)['balance']) {
            return $this->bad('Saldo tabungan tidak cukup', 422);
        }

        $model = new SavingModel();
        $id    = $model->insert([
            'user_id' => $uid,
            'type'    => $data['type'],
            'title'   => trim($data['title']),
            'amount'  => $data['amount'],
            'sv_date' => $data['sv_date'],
            'note'    => ($data['note'] ?? '') !== '' ? $data['note'] : null,
        ]);

        return $this->ok($model->find($id), 'Tabungan disimpan', 201);
    }

    /** DELETE api/savings/(:num) */
    public function delete($id = null)
    {
        $uid   = $this->userId();
        $model = new SavingModel();
        $row   = $model->where('user_id', $uid)->find($id);

        if (! $row) {
            return $this->bad('Catatan tabungan tidak ditemukan', 404);
        }

        // Menghapus setoran tidak boleh membuat saldo menjadi minus
        if ($row['type'] === 'deposit' && $this->totals($uid)['balance'] - (float) $row['amount'] < 0) {
            return $this->bad('Tidak bisa dihapus: saldo tabungan akan menjadi minus', 422);
        }

        $model->delete($id);

        return $this->ok(null, 'Catatan tabungan dihapus');
    }
}
