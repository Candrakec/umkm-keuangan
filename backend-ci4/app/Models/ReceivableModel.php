<?php

namespace App\Models;

use CodeIgniter\Model;

class ReceivableModel extends Model
{
    protected $table         = 'receivables';
    protected $primaryKey    = 'id';
    protected $returnType    = 'array';
    protected $allowedFields = ['user_id', 'customer_name', 'phone', 'amount', 'trx_date', 'due_date', 'note'];
    protected $useTimestamps = true;
}
