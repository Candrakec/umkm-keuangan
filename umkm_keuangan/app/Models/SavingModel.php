<?php

namespace App\Models;

use CodeIgniter\Model;

class SavingModel extends Model
{
    protected $table         = 'savings';
    protected $primaryKey    = 'id';
    protected $returnType    = 'array';
    protected $allowedFields = ['user_id', 'type', 'title', 'amount', 'sv_date', 'note'];
    protected $useTimestamps = true;
}
