<?php

namespace App\Controllers\Api;

use App\Models\TransactionModel;

class TransactionController extends BaseApi
{
    public function index()
    {
        $limit = min((int) ($this->request->getGet('limit') ?? 20), 100);
        $page  = max((int) ($this->request->getGet('page') ?? 1), 1);
        $type  = $this->request->getGet('type');

        $model = (new TransactionModel())->where('user_id', $this->userId());
        if (in_array($type, ['income', 'expense'], true)) {
            $model->where('type', $type);
        }

        $rows = $model->orderBy('trx_date', 'DESC')->orderBy('id', 'DESC')
            ->findAll($limit, ($page - 1) * $limit);

        return $this->ok($rows);
    }

    public function create()
    {
        $data = $this->input();

        $rules = [
            'type'     => 'required|in_list[income,expense]',
            'category' => 'required|max_length[100]',
            'amount'   => 'required|numeric|greater_than[0]',
            'trx_date' => 'required|valid_date[Y-m-d]',
            'note'     => 'permit_empty|max_length[500]',
        ];

        if (! $this->validateData($data, $rules)) {
            return $this->bad(
                array_values($this->validator->getErrors())[0] ?? 'Data tidak valid',
                422,
                $this->validator->getErrors()
            );
        }

        $model = new TransactionModel();
        $id    = $model->insert([
            'user_id'  => $this->userId(), // selalu dari token, bukan dari input
            'type'     => $data['type'],
            'category' => $data['category'],
            'amount'   => $data['amount'],
            'trx_date' => $data['trx_date'],
            'note'     => $data['note'] ?? null,
        ]);

        return $this->ok($model->find($id), 'Transaksi disimpan', 201);
    }

    public function delete($id = null)
    {
        $model = new TransactionModel();
        $row   = $model->where('user_id', $this->userId())->find($id);

        if (! $row) {
            return $this->bad('Transaksi tidak ditemukan', 404);
        }
        $model->delete($id);

        return $this->ok(null, 'Transaksi dihapus');
    }
}
