<?php

namespace App\Models;

use CodeIgniter\Model;

class ReceivablePaymentModel extends Model
{
    protected $table         = 'receivable_payments';
    protected $primaryKey    = 'id';
    protected $returnType    = 'array';
    protected $allowedFields = ['receivable_id', 'user_id', 'amount', 'paid_date', 'note'];
    protected $useTimestamps = true;
}
